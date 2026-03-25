package com.flexiwms.platform.infrastructure.operation;

import com.flexiwms.platform.infrastructure.utils.ObjectPool;

public final class OperationContextPool {

    private static final OperationContextPool.Factory factory = new OperationContextPool.Factory();

    private static final ObjectPool<OperationContext> objectPool =
            ObjectPool.create(
                    "operationContext",
                    OperationContext.class.getName(),
                    factory,
                    ObjectPool.PoolAttributes
                            .create()
                            .setIsThreadSafe(true)
                            .setInitCapacity(Runtime.getRuntime().availableProcessors()) // TODO: Make this configurable
                            .setShouldPreAllocate(true)
            );

    private OperationContextPool() {
        throw new UnsupportedOperationException("Static member Utility class, can't be instantiated");
    }

    /**
     * Returns an OperationContext from the Operation Context Pool
     */
    public static OperationContext create() {
        return objectPool.get();
    }

    private static final class Factory implements ObjectPool.ObjectFactory<OperationContext> {

        @Override
        public OperationContext createItem(ObjectPool.Disposer<OperationContext> disposer) {
            return new OperationContext().initialize(disposer);
        }

        @Override
        public OperationContext[] createItemArray(int size) {
            return new OperationContext[size];
        }
    }
}