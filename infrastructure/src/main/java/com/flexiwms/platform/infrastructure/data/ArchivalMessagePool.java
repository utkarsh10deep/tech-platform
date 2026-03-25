package com.flexiwms.platform.infrastructure.data;

import com.flexiwms.platform.infrastructure.utils.ObjectPool;

public class ArchivalMessagePool {
    private static final ArchivalMessagePool instance = new ArchivalMessagePool();
    private ObjectPool<ArchivalMessage> newPool;

    private ArchivalMessagePool() {
        this.newPool = ObjectPool.create("archivalMessagePool",
                "ArchivalMessagePool",
                new ArchivalMessagePoolFactory(),
                ObjectPool
                        .PoolAttributes.create()
                        .create()
                        .setIsThreadSafe(true)
                        .setInitCapacity(512)
                        .setShouldPreAllocate(true));
    }

    public static ArchivalMessagePool getInstance() {
        return instance;
    }

    public ArchivalMessage get() {
        return this.newPool.get();
    }

    private static final class ArchivalMessagePoolFactory implements ObjectPool.ObjectFactory<ArchivalMessage> {
        @Override
        public ArchivalMessage createItem(final ObjectPool.Disposer<ArchivalMessage> disposer) {
            return new ArchivalMessage().initialize(disposer);
        }

        @Override
        public ArchivalMessage[] createItemArray(int size) {
            return new ArchivalMessage[size];
        }
    }
}
