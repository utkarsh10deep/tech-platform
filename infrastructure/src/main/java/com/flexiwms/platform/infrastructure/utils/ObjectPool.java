package com.flexiwms.platform.infrastructure.utils;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.ObjectPoolItemStateValue;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.atomic.AtomicBoolean;

public class ObjectPool<T extends ObjectPool.ObjectPoolItem<T>> {

    private final Logger log = LogManager.getLogger(ObjectPool.class);

    private final String name;
    private final ObjectFactory<T> objectFactory;
    private final PoolAttributes poolAttributes;
    private final PoolStats poolStats;
    private final ObjectWasher washer;
    private final AtomicBoolean guard;

    private volatile T[] pool;
    private volatile long tail;
    private volatile long head;
    private volatile boolean closed;
    private boolean detachedWashEnabled;

    private ObjectPool(final String name,
                       final String creatorClassName,
                       final ObjectFactory<T> objectFactory,
                       final PoolAttributes params) {
        this.name = name + "-" + creatorClassName;
        this.objectFactory = objectFactory;
        this.poolAttributes = params == null
                ? PoolAttributes.create()
                : (PoolAttributes) params.clone();
        this.poolStats = new PoolStats();
        this.pool = objectFactory.createItemArray(this.poolAttributes.getInitCapacity());
        this.guard = this.poolAttributes.isThreadSafe
                ? new AtomicBoolean(false)
                : new AtomicBoolean(true);
        this.washer = ObjectWasher.getInstance();
        this.detachedWashEnabled =
                Settings.getInstance().getObjectPoolSettings().isDetachWashEnable();

        if (this.poolAttributes.shouldPreAllocate) {
            for (int i = 0; i < pool.length; i++) {
                putUnsafe(this.objectFactory.createItem(this::put));
            }
        }

        log.info("Pool: {}, Attributes {}, DetachedWashEnabled: {}.",
                () -> this.name,
                this.poolAttributes::toString,
                () -> this.detachedWashEnabled);

        this.washer.putPoolInRegistry(this);
    }

    public static <T extends ObjectPool.ObjectPoolItem<T>> ObjectPool<T> create(final String name,
                                                                                final String creatorClassName,
                                                                                final ObjectPool.ObjectFactory<T> objectFactory,
                                                                                final ObjectPool.PoolAttributes poolAttributes) {
        return new ObjectPool<>(name, creatorClassName, objectFactory, poolAttributes);
    }

    @SuppressWarnings("unchecked")
    public static <T extends ObjectPool.ObjectPoolItem<T>> ObjectPool<T>[] createPoolArray(int size) {
        return new ObjectPool[size];
    }

    private void acquireLock() {
        while (!guard.compareAndSet(false, true)) {
            ;
        }
    }

    private void releaseLock() {
        guard.set(false);
    }

    private T getUnsafe() {
        if (closed) {
            throw new IllegalArgumentException("Trying to access GET() pool after it has been closed.");
        }

        poolStats.gets++;

        T item;
        if (head == tail) {
            item = objectFactory.createItem(this::put);
            poolStats.misses++;
        } else {
            item = pool[(int) (tail % pool.length)];
            tail++;
            poolStats.hits++;
        }

        item.setState(ObjectPoolItemStateValue.USED);
        item.acquireReference();
        return item;
    }

    private int sizeUnsafe() {
        if (closed) {
            throw new IllegalArgumentException("Trying to access SIZE() pool after it has been closed.");
        }

        return (int) (head - tail);
    }

    private int capacityUnsafe() {
        if (closed) {
            throw new IllegalArgumentException("Trying to access CAPACITY() pool after it has been closed.");
        }

        return pool.length;
    }

    private void putUnsafe(final T item) {
        if (closed) {
            throw new IllegalArgumentException("Trying to access PUT() pool after it has been closed.");
        }

        poolStats.puts++;

        if ((head - tail == pool.length) && pool.length < poolAttributes.getMaxCapacity()) {
            final int newCapacity = Math.min(pool.length * 2, poolAttributes.getMaxCapacity());
            final T[] freshPool = objectFactory.createItemArray(newCapacity);

            for (long i = tail; i < head; i++) {
                freshPool[(int) (i % freshPool.length)] = pool[(int) (i % pool.length)];
            }

            pool = freshPool;
            poolStats.growths++;
        }

        if (head - tail < pool.length) {
            pool[(int) (head % pool.length)] = item;
            item.setState(ObjectPoolItemStateValue.WASHED);
            head++;
        } else {
            poolStats.evicts++;
        }
    }

    private void closeUnsafe() {
        if (!closed) {
            closed = true;
        }
    }

    @SuppressWarnings("unchecked")
    final void postWash(final ObjectPoolItem<?> item) {
        if (this.detachedWashEnabled) {
            poolStats.dWashes++;
        }

        if (poolAttributes.isThreadSafe) {
            acquireLock();
            try {
                putUnsafe((T) item);
            } finally {
                releaseLock();
            }
        } else {
            putUnsafe((T) item);
        }
    }

    public final T get() {
        if (poolAttributes.isThreadSafe) {
            acquireLock();
            try {
                return getUnsafe();
            } finally {
                releaseLock();
            }
        } else {
            return getUnsafe();
        }
    }

    private void put(final T item) {
        int referenceCount = item.releaseReference();

        if (referenceCount == 0) {
            this.washer.wash(item, this.name);
            return;
        }

        if (referenceCount < 0) {
            item.acquireReference();
            log.error(
                    "DISPOSE-FAIL:Pool Object reference count is {}, value of anything less than 0 is erroneous. Please check. Object {}",
                    item::currentReferenceCount,
                    item::toString
            );
        }
    }

    final int size() {
        if (poolAttributes.isThreadSafe) {
            acquireLock();
            try {
                return sizeUnsafe();
            } finally {
                releaseLock();
            }
        } else {
            return sizeUnsafe();
        }
    }

    final int capacity() {
        if (poolAttributes.isThreadSafe) {
            acquireLock();
            try {
                return capacityUnsafe();
            } finally {
                releaseLock();
            }
        } else {
            return capacityUnsafe();
        }
    }

    final public PoolStats stats() {
        return poolStats;
    }

    final public boolean isClosed() {
        if (poolAttributes.isThreadSafe) {
            acquireLock();
            try {
                return closed;
            } finally {
                releaseLock();
            }
        } else {
            return closed;
        }
    }

    final public void close() {
        if (poolAttributes.isThreadSafe) {
            acquireLock();
            try {
                closeUnsafe();
            } finally {
                releaseLock();
            }
        } else {
            closeUnsafe();
        }
    }

    final String name() {
        return this.name;
    }

    public interface Disposer<T> {
        void dispose(T item);
    }

    public interface ObjectFactory<T extends ObjectPoolItem<T>> {
        T createItem(Disposer<T> disposer);

        T[] createItemArray(int size);
    }

    public interface ObjectPoolItem<T> {
        T initialize(Disposer<T> disposer);

        T reset();

        ObjectPoolItemStateValue getState();

        void setState(ObjectPoolItemStateValue transitionState);

        int acquireReference();

        int releaseReference();

        int currentReferenceCount();
    }

    public static class PoolAttributes implements Cloneable {
        private volatile int initCapacity;
        private volatile int maxCapacity;
        private volatile boolean isThreadSafe;
        private volatile boolean shouldPreAllocate;

        private PoolAttributes() {
            this.initCapacity = 1024;
            this.maxCapacity = Integer.MAX_VALUE;
            this.shouldPreAllocate = false;
            this.isThreadSafe = false;
        }

        public static PoolAttributes create() {
            return new PoolAttributes();
        }

        final public PoolAttributes setIsThreadSafe(final boolean val) {
            isThreadSafe = val;
            return this;
        }

        final public boolean isThreadSafe() {
            return isThreadSafe;
        }

        final int getInitCapacity() {
            return initCapacity;
        }

        final public PoolAttributes setInitCapacity(final int val) {
            initCapacity = val;
            return this;
        }

        final int getMaxCapacity() {
            return maxCapacity;
        }

        final public PoolAttributes setMaxCapacity(final int val) {
            maxCapacity = val;
            return this;
        }

        public boolean isShouldPreAllocate() {
            return shouldPreAllocate;
        }

        public PoolAttributes setShouldPreAllocate(boolean shouldPreAllocate) {
            this.shouldPreAllocate = shouldPreAllocate;
            return this;
        }

        public Object clone() {
            PoolAttributes sinkObject;
            try {
                sinkObject = (PoolAttributes) super.clone();
            } catch (CloneNotSupportedException e) {
                throw new InternalError("Exception when PoolAttributes is cloned!");
            }

            sinkObject.initCapacity = initCapacity;
            sinkObject.maxCapacity = maxCapacity;
            sinkObject.shouldPreAllocate = shouldPreAllocate;
            sinkObject.isThreadSafe = isThreadSafe;
            return sinkObject;
        }

        @Override
        public String toString() {
            return "[initCapacity=" + initCapacity
                    + ", maxCapacity=" + maxCapacity
                    + ", shouldPreAllocate=" + shouldPreAllocate
                    + ", isThreadSafe=" + isThreadSafe
                    + "]";
        }
    }

    final public class PoolStats {
        private final int preAllocatedCount;

        private long putsLast;
        private long getsLast;
        private long hitsLast;
        private long missesLast;
        private long growthsLast;
        private long evictsLast;
        private long dWashesLast;

        private volatile long puts;
        private volatile long gets;
        private volatile long hits;
        private volatile long misses;
        private volatile long growths;
        private volatile long evicts;
        private volatile long dWashes;

        PoolStats() {
            if(poolAttributes.shouldPreAllocate) {
                preAllocatedCount = poolAttributes.initCapacity;
            } else {
                preAllocatedCount = 0;
            }

            initialize();
        }

        final public long puts() {
            return puts;
        }
        final public long gets() { return gets; }
        final public long hits() { return hits; }
        final public long misses() {return misses; }
        final public long evicts() {return evicts; }
        final public long growths() {return growths; }
        final public long preallocated() {return preAllocatedCount; }
        final public long detatchedWashes() {return dWashes; }

        public long missesLast() {
            return missesLast;
        }

        private void initialize() {
            stamp(puts, gets, hits, misses, growths, evicts, dWashes);
        }

        private void stamp(final long puts,
                           final long gets,
                           final long hits,
                           final long misses,
                           final long growths,
                           final long evicts,
                           final long dWashes) {
            putsLast = puts;
            getsLast = gets;
            hitsLast = hits;
            missesLast = misses;
            growthsLast = growths;
            evictsLast = evicts;
            dWashesLast = dWashes;
        }

        final void reset() {
            stamp(this.puts, this.gets, this.hits, this.misses, this.growths, this.evicts, this.dWashes);
        }
    }
}
