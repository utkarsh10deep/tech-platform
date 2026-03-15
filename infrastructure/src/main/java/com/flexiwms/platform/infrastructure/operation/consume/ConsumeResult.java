package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class ConsumeResult {

    public static final ConsumeResult EMPTY = new EmptyResult();

    private boolean cancelled;

    private final Supplier<CompletableFuture<Boolean>> projectionCreator = CompletableFuture::new;

    private volatile CompletableFuture<Boolean> projectionFuture = null;

    boolean isCancelled() {
        return cancelled;
    }

    ConsumeResult setCancelled(final boolean cancelled) {
        this.cancelled = cancelled;
        return this;
    }

    public CompletableFuture<Boolean> getProjection() {
        if (projectionFuture == null) {
            projectionFuture = projectionCreator.get();
        }
        return projectionFuture;
    }

    private static final class EmptyResult extends ConsumeResult {

        @Override
        public ConsumeResult setCancelled(final boolean cancelled) {
            throw new NonTransientException("Cannot modify empty result");
        }
    }
}
