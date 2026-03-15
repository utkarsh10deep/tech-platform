package com.flexiwms.platform.infrastructure.operation.consume;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.ConsumeException;
import com.flexiwms.platform.infrastructure.operation.DeadLetterWriter;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.ThreadUtil;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.sun.net.httpserver.Authenticator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * Class that represents the behavior exhibited by the consume pipeline when one
 * of the messages being processed causes an exception.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "failureBehaviorType")
@JsonSubTypes({
        @JsonSubTypes.Type(value = FailureBehavior.class, name = "BLOCK"),
        @JsonSubTypes.Type(value = FailureBehavior.class, name = "LOG_AND_CONTINUE"),
        @JsonSubTypes.Type(value = FailureBehavior.class, name = "RETHROW"),
        @JsonSubTypes.Type(value = FailureBehavior.class, name = "CANCEL"),
        @JsonSubTypes.Type(value = FailureBehavior.DeadLetter.class, name = "DEAD_LETTER"),
        @JsonSubTypes.Type(value = FailureBehavior.class, name = "DEAD_LETTER_AND_NACK"),
        @JsonSubTypes.Type(value = FailureBehavior.class, name = "RETRY_PIPELINE")
})
public class FailureBehavior {

    public static final FailureBehavior BLOCK = new FailureBehavior(FailureBehaviorType.BLOCK);
    public static final FailureBehavior LOG_AND_CONTINUE = new FailureBehavior(FailureBehaviorType.LOG_AND_CONTINUE);
    public static final FailureBehavior RETHROW = new FailureBehavior(FailureBehaviorType.RETHROW);
    public static final FailureBehavior CANCEL = new FailureBehavior(FailureBehaviorType.CANCEL);

    private static final String NACK_SUFFIX = "-FailureNack";
    private static final String NACK_EVENT_TYPE_KEY = "eventType";
    private static final RetryPolicy NACK_RETRY_POLICY;

    private static final Logger log = LogManager.getLogger(FailureBehavior.class);

    @JsonProperty
    private FailureBehaviorType failureBehaviorType;

    static {
        NACK_RETRY_POLICY =
                new RetryPolicy.FiniteRetry(
                        new RetryPolicy.LinearBackoff(Duration.ofMillis(500)), 3);
    }

    @JsonCreator
    public FailureBehavior() {
    }

    private FailureBehavior(FailureBehaviorType type) {
        failureBehaviorType = type;
    }

    public FailureBehaviorType getFailureBehaviorType() {
        return failureBehaviorType;
    }

    public CompletableFuture<ConsumeResult> apply(
            final String consumerName,
            final String identifier,
            final String replayDestination,
            final Throwable ex,
            final Message message,
            final OperationContext context,
            final Pipeline pipeline) {

        final var result = ConsumeResult.EMPTY;
        context.apply();

        switch (getFailureBehaviorType()) {

            case BLOCK:
                try {
                    log.error(
                            "Exception while consuming from source={}. Blocking consumer={} indefinitely.",
                            identifier,
                            consumerName,
                            ex);
                    Thread.sleep(Long.MAX_VALUE);
                } catch (final InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new ConsumeException("Could not block consumption for exception", ex);
                }
                break;

            case LOG_AND_CONTINUE:
                log.error(
                        "Exception while consuming from source={}. Logging and moving on.",
                        identifier,
                        ex);
                break;

            case RETHROW:
                if (ex instanceof ConsumeException) {
                    log.error(
                            "Exception while consuming from source={}. Rethrowing.",
                            identifier,
                            ex);
                    throw (ConsumeException) ex;
                } else {
                    throw new ConsumeException("Rethrowing exception while consuming", ex);
                }

            case CANCEL:
                log.error(
                        "Exception while consuming from source={}. Cancelling consumer={}.",
                        identifier,
                        ex);
                return CompletableFuture.completedFuture(new ConsumeResult().setCancelled(true));

            case DEAD_LETTER:
                log.error(
                        "Exception while consuming. Writing to the dead letter resource and moving on.",
                        ex);

                final var deadLetter = (DeadLetter) this;

                final var deadLetterContext =
                        new DeadLetterWriter.Context(
                                consumerName,
                                identifier,
                                replayDestination,
                                ex,
                                deadLetter.isSafeToLog(),
                                context);

                return DeadLetterWriter.writeAsync(
                                deadLetterContext,
                                message,
                                deadLetter.getDeadLetterResource())
                        .thenApply(wr -> result);

            case RETRY_PIPELINE:
                final var retryPipeline = (RetryPipeline) this;
                final var retryCount = retryPipeline.retryCount;
                final var continueRetry = retryPipeline.continueRetry(retryCount, ex);

                if (continueRetry) {
                    log.warn(
                            "Exception while consuming. Attempting retry count={}",
                            retryCount,
                            ex);
                    return pipeline
                            .withFailureBehavior(
                                    retryPipeline.prepareNext(),
                                    consumerName,
                                    identifier,
                                    replayDestination)
                            .execute(message, context);
                } else {
                    log.warn(
                            "Exception while consuming. Retry condition is false. Applying fallback behavior.",
                            ex);
                    return retryPipeline
                            .getFallback()
                            .apply(
                                    consumerName,
                                    identifier,
                                    replayDestination,
                                    ex,
                                    message,
                                    context,
                                    pipeline);
                }

            default:
                break;
        }

        return CompletableFuture.completedFuture(result);
    }

    public enum FailureBehaviorType {
        BLOCK,
        LOG_AND_CONTINUE,
        RETHROW,
        CANCEL,
        DEAD_LETTER,
        RETRY_PIPELINE,
        DEAD_LETTER_AND_NACK,
        CUSTOM_FAILURE_BEHAVIOR
    }

    public static class DeadLetter extends FailureBehavior {

        private final ResourceDefinition deadLetterResource;
        private final boolean safeToLog;

        @JsonCreator
        public DeadLetter(
                @JsonProperty("uri") String uri,
                @JsonProperty("isSafeToLog") boolean isSafeToLog) {
            this(ResourceFactory.parse(uri), isSafeToLog);
        }

        public DeadLetter(ResourceDefinition deadLetterResource, boolean isSafeToLog) {
            super(FailureBehaviorType.DEAD_LETTER);
            this.deadLetterResource = deadLetterResource;
            this.safeToLog = isSafeToLog;
        }

        public DeadLetter(ResourceDefinition deadLetterResource) {
            this(deadLetterResource, true);
        }

        public boolean isSafeToLog() {
            return safeToLog;
        }

        public ResourceDefinition getDeadLetterResource() {
            return deadLetterResource;
        }
    }

    public static class DeadLetterAndNack extends FailureBehavior {

        private final DeadLetter deadLetter;
        private final ResourceDefinition nackSink;
        private final String nackEventType;
        private final BiFunction<Message, Throwable, Object> nackProvider;

        public DeadLetterAndNack(
                final DeadLetter deadLetter,
                final ResourceDefinition nackSink,
                final String nackEventType,
                final BiFunction<Message, Throwable, Object> nackProvider) {

            super(FailureBehaviorType.DEAD_LETTER_AND_NACK);
            this.deadLetter = deadLetter;
            this.nackSink = nackSink;
            this.nackEventType = nackEventType;
            this.nackProvider = nackProvider;
        }

        public DeadLetter getDeadLetter() {
            return deadLetter;
        }

        public ResourceDefinition getNackSink() {
            return nackSink;
        }

        public Optional<String> getNackEventType() {
            return Optional.ofNullable(nackEventType);
        }

        public BiFunction<Message, Throwable, Object> getNackProvider() {
            return nackProvider;
        }
    }

    public static class DeadLetterAndNackBuilder {

        private static final String DEFAULT_STATUS = "";
        private static final String DEFAULT_SINK = "blackhole://T0N618";

        private final DeadLetter deadLetter;
        private ResourceDefinition nackSink;
        private boolean includeOriginalPayload;
        private String nackEventType;
        private BiFunction<Message, Throwable, String> statusProvider;
        private BiFunction<Message, Throwable, String> reasonProvider;

        public DeadLetterAndNackBuilder(final DeadLetter deadLetter) {
            this.deadLetter = deadLetter;

            nackSink = ResourceFactory.parse(DEFAULT_SINK);
            includeOriginalPayload = false;
            nackEventType = null;

            statusProvider = (message, ex) -> DEFAULT_STATUS;
            reasonProvider = (message, ex) -> ex.getLocalizedMessage();
        }

        public DeadLetterAndNackBuilder withNackSink(final ResourceDefinition nackSink) {
            this.nackSink = nackSink;
            return this;
        }

        public DeadLetterAndNackBuilder withIncludeOriginalPayload(
                final boolean includeOriginalPayload) {
            this.includeOriginalPayload = includeOriginalPayload;
            return this;
        }
        public DeadLetterAndNackBuilder withNackEventType(final String nackEventType) {
            this.nackEventType = nackEventType;
            return this;
        }
        public DeadLetterAndNackBuilder withStatusProvider(
                final BiFunction<Message, Throwable, String> statusProvider) {
            this.statusProvider = statusProvider;
            return this;
        }
        public DeadLetterAndNackBuilder withReasonProvider(
                final BiFunction<Message, Throwable, String> reasonProvider) {
            this.reasonProvider = reasonProvider;
            return this;
        }

        public DeadLetterAndNack build() {
            return new DeadLetterAndNack(
                    deadLetter,
                    nackSink,
                    nackEventType,
                    (message, ex) ->
                            new Nack()
                                    .setReason(reasonProvider.apply(message, ex))
                                    .setStatus(statusProvider.apply(message, ex))
                                    .setOriginalPayload(includeOriginalPayload ? new String(message.getData()) : null));

        }
    }

    public static class RetryPipeline extends FailureBehavior {
        private final FailureBehavior fallback;
        private final BiFunction<Integer, Throwable, Boolean> continueRetry;
        private final Duration retryDelay;
        private final int retryCount;

        public RetryPipeline(final BiFunction<Integer, Throwable, Boolean> continueRetry,
                             final FailureBehavior fallback) {
            this(continueRetry, fallback, Duration.ZERO);
        }

        public RetryPipeline(final BiFunction<Integer, Throwable, Boolean> continueRetry,
                             final FailureBehavior fallback,
                             final Duration retryDelay) {
            this(continueRetry, fallback, retryDelay, 0);
        }

        RetryPipeline(final BiFunction<Integer, Throwable, Boolean> continueRetry,
                      final FailureBehavior fallback,
                      final Duration retryDelay,
                      final int retryCount) {
            super(FailureBehaviorType.RETRY_PIPELINE);
            this.continueRetry = continueRetry;
            this.fallback = fallback;
            this.retryDelay = retryDelay;
            this.retryCount = retryCount;
        }

        public FailureBehavior getFallback() {
            return fallback;
        }
        public Duration getRetryDelay() {
            return retryDelay;
        }
        boolean continueRetry(final int retryCount, final Throwable ex) {
            return continueRetry.apply(retryCount, ex);
        }
        RetryPipeline prepareNext() {
            if(!retryDelay.isZero()) {
                ThreadUtil.sleepCurrentThread(retryDelay.toMillis());
            }
            return new RetryPipeline(continueRetry, fallback, retryDelay, retryCount + 1);
        }
    }

    public static class CustomFailureBehavior extends FailureBehavior {
        private final PipelineFailureHandler failureHandler;

        public CustomFailureBehavior(final PipelineFailureHandler failureHandler) {
            super(FailureBehaviorType.CUSTOM_FAILURE_BEHAVIOR);
            if(failureHandler == null) {
                throw new IllegalArgumentException("Failure handler cannot be null for custom failure behavior");
            }
            this.failureHandler = failureHandler;
        }

        @Override
        public CompletableFuture<ConsumeResult> apply(String consumerName, String identifier, String replayDestination, Throwable ex, Message message, OperationContext context, Pipeline pipeline) {
            return failureHandler.handleFailure(consumerName, identifier, replayDestination, ex, message, context, pipeline);
        }
    }

}


