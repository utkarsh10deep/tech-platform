package com.flexiwms.core.handlers;

import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;

public class ProjectionHandler {
    private Handler<?, ?> handler;
    private ConsumeProperties consumeProperties;

    public ProjectionHandler(Handler<?, ?> handler, ConsumeProperties consumeProperties) {
        this.handler = handler;
        this.consumeProperties = consumeProperties;
    }

    public Handler<?, ?> getHandler() {
        return handler;
    }

    public ProjectionHandler setHandler(Handler<?, ?> handler) {
        this.handler = handler;
        return this;
    }

    public ConsumeProperties getConsumeProperties() {
        return consumeProperties;
    }

    public ProjectionHandler setConsumeProperties(ConsumeProperties consumeProperties) {
        this.consumeProperties = consumeProperties;
        return this;
    }
}
