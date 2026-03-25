package com.flexiwms.platform.infrastructure.operation;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.exceptions.RetriesAbortedException;
import com.flexiwms.platform.infrastructure.exceptions.RetriesExhaustedException;
import com.flexiwms.platform.infrastructure.function.SerializablePredicate;
import net.jodah.failsafe.Failsafe;
import net.jodah.failsafe.event.ExecutionAttemptedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static com.google.common.base.Preconditions.checkNotNull;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = RetryPolicy.InfiniteRetry.class, name = "infinite"),
        @JsonSubTypes.Type(value = RetryPolicy.FiniteRetry.class, name = "finite")
})
public abstract class RetryPolicy {

    public static final RetryPolicy NONE = new NoRetry();

    private static final Logger log = LogManager.getLogger(RetryPolicy.class);

    @JsonProperty
    private final SerializablePredicate<Throwable> abortCondition;

    @JsonProperty
    private Integer exceptionMessageLengthLimit = null;

    protected RetryPolicy() {
        this.abortCondition = null;
    }

    protected RetryPolicy(final SerializablePredicate<Throwable> abortCondition) {
        checkNotNull(abortCondition);
        this.abortCondition = abortCondition;
    }

    public RetryPolicy setExceptionMessageLengthLimit(int exceptionMessageLengthLimit) {
        this.exceptionMessageLengthLimit = exceptionMessageLengthLimit;
        return this;
    }

    public abstract <T> CompletableFuture<T> execute(final OperationContext context,
                                                     final Supplier<CompletableFuture<T>> operation);

    protected <T> CompletableFuture<T> execute(final OperationContext context,
                                               final Supplier<CompletableFuture<T>> operation,
                                               final net.jodah.failsafe.RetryPolicy<T> policy) {

        final var aborted = new AtomicBoolean(false);
        final var retriesExhausted = new AtomicBoolean(false);

        final var finalPolicy =
                policy
                        .abortOn(abortCondition)
                        .onFailedAttempt(evt -> {
                            if (evt.getAttemptCount() == 1) {
                                context.apply();
                                if (exceptionMessageLengthLimit == null) {
                                    log.error("Operation failed to execute. Starting retry.", evt.getLastFailure());
                                } else {
                                    logFailureMessage(evt);
                                }
                            }
                        })
                        .onRetry(evt -> {
                            context.apply();
                            log.warn("Retry attempt count={}", evt.getAttemptCount());
                        })
                        .onAbort(evt -> {
                            context.apply();
                            log.warn("Retry attempts aborted", evt.getFailure());
                            aborted.set(true);
                        })
                        .onRetriesExceeded(evt -> {
                            context.apply();
                            log.warn("Retry attempts exceeded configured count", evt.getFailure());
                            retriesExhausted.set(true);
                        });

        final var result = new CompletableFuture<T>();

        Failsafe
                .with(finalPolicy)
                .getStageAsync(operation::get)
                .whenComplete((r, ex) -> {
                    if (ex == null) {
                        result.complete(r);
                        return;
                    }

                    if (aborted.get()) {
                        result.completeExceptionally(new RetriesAbortedException(ex));
                        return;
                    }

                    if (retriesExhausted.get()) {
                        result.completeExceptionally(new RetriesExhaustedException(ex));
                    }
                });

        return result;
    }

    private <T> void logFailureMessage(ExecutionAttemptedEvent<T> evt) {
        final var ex = evt.getLastFailure();
        final var msg = ex.getLocalizedMessage();
        final var trimmed = msg.length() > exceptionMessageLengthLimit
                ? msg.substring(0, exceptionMessageLengthLimit)
                : msg;

        final var stackTop = ex.getStackTrace().length >= 1 ? ex.getStackTrace()[0] : "";
        final var retryMsg = "Message: " + trimmed + " .. Stack Preview: " + stackTop;

        log.error("Operation failed to execute, starting retry. {}", retryMsg);
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = LinearBackoff.class, name = "linear"),
            @JsonSubTypes.Type(value = ExponentialBackoff.class, name = "exponential")
    })
    public interface Backoff {
        <T> net.jodah.failsafe.RetryPolicy<T> getPolicy(int maxRetries);
    }

    public static class LinearBackoff implements Backoff {

        @JsonProperty
        private Duration delay;

        @JsonCreator
        public LinearBackoff() {
        }

        public LinearBackoff(final Duration delay) {
            this.delay = delay;
        }

        @Override
        public <T> net.jodah.failsafe.RetryPolicy<T> getPolicy(final int maxRetries) {
            return new net.jodah.failsafe.RetryPolicy<T>()
                    .withDelay(delay)
                    .withMaxRetries(maxRetries)
                    .abortOn(NonTransientException.class);
        }
    }

    public static class ExponentialBackoff implements Backoff {

        @JsonProperty
        private long delay;

        @JsonProperty
        private long maxDelay;

        @JsonProperty
        private ChronoUnit chronoUnit;

        @JsonCreator
        public ExponentialBackoff() {
        }

        public ExponentialBackoff(final long delay,
                                  final long maxDelay,
                                  final ChronoUnit chronoUnit) {
            this.delay = delay;
            this.maxDelay = maxDelay;
            this.chronoUnit = chronoUnit;
        }

        @Override
        public <T> net.jodah.failsafe.RetryPolicy<T> getPolicy(final int maxRetries) {
            return new net.jodah.failsafe.RetryPolicy<T>()
                    .withBackoff(delay, maxDelay, chronoUnit)
                    .withMaxRetries(maxRetries)
                    .abortOn(NonTransientException.class);
        }
    }

    public static class InfiniteRetry extends RetryPolicy {

        @JsonProperty
        private Backoff backoff;

        @JsonCreator
        public InfiniteRetry() {
            super(x -> false);
        }

        public InfiniteRetry(final Backoff backoff) {
            this(backoff, x -> false);
        }

        public InfiniteRetry(final Backoff backoff,
                             final SerializablePredicate<Throwable> abortCondition) {
            super(abortCondition);
            checkNotNull(backoff);
            this.backoff = backoff;
        }

        @Override
        public <T> CompletableFuture<T> execute(final OperationContext context,
                                                final Supplier<CompletableFuture<T>> operation) {
            return execute(context, operation, backoff.getPolicy(Integer.MAX_VALUE));
        }
    }

    public static class FiniteRetry extends RetryPolicy {

        @JsonProperty
        private Backoff backoff;

        @JsonProperty
        private int maxRetries;

        @JsonCreator
        public FiniteRetry() {
            super(x -> false);
        }

        public FiniteRetry(final Backoff backoff,
                           final int maxRetries) {
            this(backoff, maxRetries, x -> false);
        }

        public FiniteRetry(final Backoff backoff,
                           final int maxRetries,
                           final SerializablePredicate<Throwable> abortCondition) {
            super(abortCondition);
            checkNotNull(backoff);
            this.backoff = backoff;
            this.maxRetries = maxRetries;
        }

        @Override
        public <T> CompletableFuture<T> execute(final OperationContext context,
                                                final Supplier<CompletableFuture<T>> operation) {
            return execute(context, operation, backoff.getPolicy(maxRetries));
        }
    }

    private static class NoRetry extends RetryPolicy {

        public NoRetry() {
            super(x -> false);
        }

        @Override
        public <T> CompletableFuture<T> execute(final OperationContext context,
                                                final Supplier<CompletableFuture<T>> operation) {
            return operation.get();
        }
    }
}
