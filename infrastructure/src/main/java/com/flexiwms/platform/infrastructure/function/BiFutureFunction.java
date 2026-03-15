package com.flexiwms.platform.infrastructure.function;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

@FunctionalInterface
public interface BiFutureFunction<T, U, R> {

    CompletableFuture<R> apply(T t, U u);

    default <V> BiFutureFunction<T, U, V> andThen(Function<? super R, ? extends V> after) {
        Objects.requireNonNull(after);

        return (T t, U u) -> {
            final var previousFunction = apply(t, u);
            return previousFunction.thenApply(after);
        };
    }
}
