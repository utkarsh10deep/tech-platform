package com.flexiwms.platform.infrastructure.function;

import java.util.concurrent.CompletableFuture;

@FunctionalInterface
public interface BiFutureConsumer<T, U> {
    CompletableFuture<Boolean> accept(T t, U u);
}
