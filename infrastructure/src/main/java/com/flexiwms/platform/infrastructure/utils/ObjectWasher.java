package com.flexiwms.platform.infrastructure.utils;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualPoolMetrics;
import com.lmax.disruptor.EventFactory;
import com.lmax.disruptor.EventHandler;
import com.lmax.disruptor.dsl.ProducerType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ObjectWasher {

    private static ObjectWasher instance = null;

    static {
        instance = new ObjectWasher();
    }

    private final ObjectPoolRegistry objectPoolRegistry;
    private final DisruptorWrapper<DetachedWashEvent> disruptorWrapper;
    private final boolean isDetachedWashEnabled;

    private ObjectWasher() {
        this.objectPoolRegistry = new ObjectPoolRegistry();
        this.isDetachedWashEnabled =
                Settings.getInstance().getObjectPoolSettings().isDetachWashEnable();

        if (this.isDetachedWashEnabled) {
            int numOfConsumers =
                    Settings.getInstance().getObjectPoolSettings().getNumOfConsumers();
            int bufferSize =
                    Settings.getInstance().getObjectPoolSettings().getBufferSize();

            final List<DetachedWashEventHandler> handlers =
                    new ArrayList<>(numOfConsumers);

            for (int i = 0; i < numOfConsumers; i++) {
                handlers.add(new DetachedWashEventHandler(i, numOfConsumers));
            }

            this.disruptorWrapper = DisruptorWrapper.create(
                    "objectWasherThread",
                    "objectWasherDisruptor",
                    DisruptorWrapper.DisruptorAttributes.create()
                            .setRingBufferSize(bufferSize)
                            .setProducerType(ProducerType.MULTI),
                    new DetachedWashEvent(),
                    handlers,
                    Optional.empty()
            );
            return;
        }

        disruptorWrapper = null;
    }

    public static ObjectWasher getInstance() {
        return instance;
    }

    final void wash(final ObjectPool.ObjectPoolItem<?> item, final String poolName) {
        if (this.isDetachedWashEnabled) {
            long next = disruptorWrapper.getLocalRingBuffer().next();
            try {
                DetachedWashEvent event =
                        disruptorWrapper.getLocalRingBuffer().get(next);
                event.item = item;
                event.poolName = poolName;
            } finally {
                disruptorWrapper.getLocalRingBuffer().publish(next);
            }
        } else {
            washAndPut(item, poolName);
        }
    }

    final void putPoolInRegistry(final ObjectPool<?> pool) {
        this.objectPoolRegistry.put(pool);
    }

    private ObjectPool<?> getPoolFromRegistry(final String name) {
        return this.objectPoolRegistry.get(name);
    }

    final public void returnPoolMetrics(
            List<IndividualPoolMetrics> individualPoolMetricsList) {

        for (Map.Entry<String, ObjectPool<?>> entry :
                this.objectPoolRegistry.livePools.entrySet()) {

            final ObjectPool<?> objectPool = entry.getValue();
            final ObjectPool<?>.PoolStats stats = objectPool.stats();

            if ((stats.misses() - stats.missesLast()) > 0) {
                IndividualPoolMetrics metrics = IndividualPoolMetrics.create();
                metrics.setCapacity(objectPool.capacity());
                metrics.setdWashes(stats.detatchedWashes());
                metrics.setEvicts(stats.evicts());
                metrics.setGets(stats.gets());
                metrics.setGrowths(stats.growths());
                metrics.setHits(stats.hits());
                metrics.setMisses(stats.misses());
                metrics.setPuts(stats.puts());
                metrics.setSize(objectPool.size());
                metrics.setPreAllocated(stats.preallocated());
                metrics.setPoolName(entry.getKey());

                individualPoolMetricsList.add(metrics);
            }

            stats.reset();
        }
    }

    private void washAndPut(final ObjectPool.ObjectPoolItem<?> poolItem,
                            final String poolName) {
        poolItem.reset();
        getPoolFromRegistry(poolName).postWash(poolItem);
    }

    final private static class ObjectPoolRegistry {

        final private ConcurrentHashMap<String, ObjectPool<?>> livePools;

        private ObjectPoolRegistry() {
            this.livePools = new ConcurrentHashMap<>(64);
        }

        private void put(final ObjectPool<?> pool) {
            if (this.livePools.putIfAbsent(pool.name(), pool) != null) {
                throw new IllegalStateException(
                        "Duplicate pool found in PoolRegistry.");
            }
        }

        private ObjectPool<?> get(final String name) {
            return this.livePools.get(name);
        }
    }

    final private class DetachedWashEventHandler
            implements EventHandler<DetachedWashEvent> {

        private final int handlerNumber;
        private final int totalHandlers;

        DetachedWashEventHandler(final int handlerNumber,
                                 final int totalHandlers) {
            this.handlerNumber = handlerNumber;
            this.totalHandlers = totalHandlers;
        }

        @Override
        public void onEvent(DetachedWashEvent event,
                            long sequence,
                            boolean endOfBatch) {

            int modValue =
                    Math.abs(event.poolName.hashCode()) % this.totalHandlers;

            if (modValue == this.handlerNumber) {
                washAndPut(event.item, event.poolName);
            }
        }
    }

    final private static class DetachedWashEvent
            implements EventFactory<DetachedWashEvent> {

        ObjectPool.ObjectPoolItem<?> item;
        String poolName;

        @Override
        public DetachedWashEvent newInstance() {
            return new DetachedWashEvent();
        }
    }
}
