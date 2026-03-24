package com.flexiwms.platform.infrastructure.utils;


import com.flexiwms.platform.infrastructure.function.ActionEx;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.function.SupplierEx;
import com.flexiwms.platform.infrastructure.operation.OperationContext;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public final class MeasureUtil {

    private MeasureUtil() {
    }

    private static <T, U, R> R measure(BiFunction<T, U, R> function,
                                       T t,
                                       U u,
                                       String group,
                                       String label,
                                       String tag) {
        return withMeasure((Supplier<R>) () -> function.apply(t, u), group, label, tag);
    }

    private static <T, U extends OperationContext> CompletableFuture<T> measure(CompletableFuture<T> async,
                                                                                U context,
                                                                                final String group,
                                                                                final String label,
                                                                                final String tag) {
        final long start = System.nanoTime();
        return async.thenApply((T t) -> {
            final var end = System.nanoTime();
            final var elapsed = end - start;
            context.apply();
            MetricsUtil.createAndRecordHistogramMetricValueInNanos(group, label, tag, elapsed);
            return t;
        });
    }

    private static <T, U extends OperationContext, R> CompletableFuture<R> measure(BiFutureFunction<T, U, R> function,
                                                                                   T t,
                                                                                   U u,
                                                                                   String group,
                                                                                   String label,
                                                                                   String tag) {
        final var start = System.nanoTime();
        return function.apply(t, u)
                .thenApply((R r) -> {
                    final var end = System.nanoTime();
                    final var elapsed = end - start;
                    u.apply();
                    MetricsUtil.createAndRecordHistogramMetricValueInNanos(group, label, tag, elapsed);
                    return r;
                });
    }

    public static <Ex extends Throwable> void withMeasure(ActionEx<Ex> function,
                                                          String group,
                                                          String label,
                                                          String tag) throws Ex {
        final var start = System.nanoTime();
        function.invoke();
        final var end = System.nanoTime();
        final var elapsed = end - start;
        MetricsUtil.createAndRecordHistogramMetricValueInNanos(group, label, tag, elapsed);
    }

    public static <R, Ex extends Throwable> R withMeasure(SupplierEx<R, Ex> function,
                                                          String group,
                                                          String label,
                                                          String tag) throws Ex {
        final var start = System.nanoTime();
        final var result = function.get();
        final var end = System.nanoTime();
        final var elapsed = end - start;
        MetricsUtil.createAndRecordHistogramMetricValueInNanos(group, label, tag, elapsed);
        return result;
    }

    public static <R> R withMeasure(Supplier<R> function,
                                    String group,
                                    String label,
                                    String tag) {
        final var start = System.nanoTime();
        final var result = function.get();
        final var end = System.nanoTime();
        final var elapsed = end - start;
        MetricsUtil.createAndRecordHistogramMetricValueInNanos(group, label, tag, elapsed);
        return result;
    }

    public static <T, U extends OperationContext, R> BiFunction<T, U, R> withMeasure(BiFunction<T, U, R> function,
                                                                                     String group,
                                                                                     String label,
                                                                                     String tag) {
        return (T t, U u) -> measure(function, t, u, group, label, tag);
    }

    public static <T, U extends OperationContext> CompletableFuture<T> withMeasure(CompletableFuture<T> future,
                                                                                   U context,
                                                                                   String group,
                                                                                   String label,
                                                                                   String tag) {
        return measure(future, context, group, label, tag);
    }

    public static <T, U extends OperationContext, R> BiFutureFunction<T, U, R> withMeasure(BiFutureFunction<T, U, R> function,
                                                                                           String group,
                                                                                           String label,
                                                                                           String tag) {
        return (T t, U u) -> measure(function, t, u, group, label, tag);
    }
}
