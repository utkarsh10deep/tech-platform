package com.flexiwms.platform.infrastructure.data;

import com.flexiwms.platform.infrastructure.utils.ObjectPool;

public class MessagePool {
    private static final MessagePool instance = new MessagePool();
    private ObjectPool<Message> newPool;

    private MessagePool() {
        this.newPool = ObjectPool.create("messagePool",
                "MessagePool",
                new MessagePoolFactory(),
                ObjectPool
                        .PoolAttributes
                        .create()
                        .setIsThreadSafe(true)
                        .setInitCapacity(512)
                        .setShouldPreAllocate(true));
    }

    public static MessagePool getInstance() {
        return instance;
    }

    public Message get() {
        return newPool.get();
    }

    private static final class MessagePoolFactory implements ObjectPool.ObjectFactory<Message> {
        @Override
        public Message createItem(final ObjectPool.Disposer<Message> disposer) {
            return new Message().initialize(disposer);
        }

        @Override
        public Message[] createItemArray(int size) {
            return new Message[size];
        }
    }


}
