package com.flexiwms.platform.infrastructure.function;

import java.util.concurrent.CompletableFuture;

public interface FutureConsumer<T> {
    CompletableFuture<Boolean> accept(T t);
}
