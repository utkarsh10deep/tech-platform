package com.flexiwms.platform.infrastructure.operation.consume;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationProperties;
import com.flexiwms.platform.infrastructure.operation.headers.PlatformOperationHeaders;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;
import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Class that represents the properties that can be passed to a consume operation
 * to control additional behaviors on it.
 */
public final class ConsumeProperties extends OperationProperties {

    /**
     * The constant that can be used when propagation filter does not want to propagate anything.
     */
    public static final PropagatableHeader NO_PROPAGATION_HEADER_FILTER = header -> false;
    public static final TraceableHeader NO_TRACEABLE_HEADER_FILTER = header -> false;
    public static final PropertiesHeader NO_PROPERTIES_HEADER_FILTER = header -> false;

    /**
     * The empty properties that contain all the default values.
     */
    public static final ConsumeProperties EMPTY = new ConsumePropertiesBuilder().build();

    private final FailureBehavior failureBehavior;
    private final Supplier<Boolean> cancellationSource;
    private final Predicate<Message> filter;

    private final PropagatableHeader propagatedHeaderFilter;
    private final TraceableHeader traceableHeaderFilter;
    private final PropertiesHeader propertiesHeaderFilter;

    private final ConsumeInformation consumeInfo;
    private final int parallelismFactor;
    private final Function<Message.Metadata, Optional<String>> partitionId;

    /**
     * This constructor is solely added to avoid serialization issues.
     * Do not use this for general cases.
     * Use ConsumePropertiesBuilder instead.
     */
    public ConsumeProperties() {
        super("", PlatformTraceHeaders.getInstance(), PlatformOperationHeaders.getInstance());

        this.failureBehavior = Settings.getInstance().getDefaultFailureBehavior();
        this.cancellationSource = () -> false;
        this.filter = message -> true;

        this.propagatedHeaderFilter = NO_PROPAGATION_HEADER_FILTER;
        this.traceableHeaderFilter = NO_TRACEABLE_HEADER_FILTER;
        this.propertiesHeaderFilter = NO_PROPERTIES_HEADER_FILTER;

        this.partitionId = metadata -> Optional.empty();

        this.parallelismFactor = 1;
        this.consumeInfo = new ConsumeInformation(
                "",
                PlatformTraceHeaders.getInstance(),
                PlatformOperationHeaders.getInstance(),
                partitionId,
                parallelismFactor
        );
    }

    public ConsumeProperties(final String name,
                             final FailureBehavior failureBehavior,
                             final Predicate<Message> filter,
                             final Supplier<Boolean> cancellationSource,
                             final PropagatableHeader propagatedHeaderFilter,
                             final TraceableHeader traceableHeaderFilter,
                             final PropertiesHeader propertiesHeaderFilter,
                             final TraceHeaders traceHeaders,
                             final OperationHeaders operationHeaders,
                             final Function<Message.Metadata, Optional<String>> partitionId,
                             final int parallelismFactor) {

        super(name, traceHeaders, operationHeaders);

        checkNotNull(failureBehavior);
        checkNotNull(filter);
        checkNotNull(cancellationSource);

        checkNotNull(propagatedHeaderFilter);
        checkNotNull(traceableHeaderFilter);
        checkNotNull(propertiesHeaderFilter);

        this.filter = filter;
        this.propagatedHeaderFilter = propagatedHeaderFilter;
        this.traceableHeaderFilter = traceableHeaderFilter;
        this.propertiesHeaderFilter = propertiesHeaderFilter;
        this.partitionId = partitionId;

        this.failureBehavior = failureBehavior;
        this.cancellationSource = cancellationSource;
        this.parallelismFactor = parallelismFactor;
        this.consumeInfo = new ConsumeInformation(name, traceHeaders, operationHeaders, partitionId, parallelismFactor);
    }

    /**
     * This constructor is created to copy the properties of an existing ConsumeProperties with a different name.
     */
    public ConsumeProperties(final ConsumeProperties consumeProperties, final String name) {
        this(
                name,
                consumeProperties.failureBehavior,
                consumeProperties.filter,
                consumeProperties.cancellationSource,
                consumeProperties.propagatedHeaderFilter,
                consumeProperties.traceableHeaderFilter,
                consumeProperties.propertiesHeaderFilter,
                consumeProperties.getTraceHeaders(),
                consumeProperties.getOperationHeaders(),
                consumeProperties.partitionId,
                consumeProperties.parallelismFactor
        );
    }

    /**
     * Gets the behavior that determines what happens when a certain message processed in this
     * consume pipeline causes an exception while processing.
     *
     * @return the configured failure behavior
     */
    public FailureBehavior getFailureBehavior() {
        return failureBehavior;
    }

    /**
     * Gets the function that is evaluated after every message's processing to check if the owner
     * of this pipeline has requested it to be cancelled.
     *
     * @return the configured cancellation source
     */
    public Supplier<Boolean> getCancellationSource() {
        return cancellationSource;
    }

    /**
     * Gets the "truthy" filter to be applied to all messages before they are passed through
     * the stages of the pipeline.
     *
     * @return the configured filter
     */
    public Predicate<Message> getFilter() {
        return filter;
    }

    /**
     * @return the configured propagation header filter.
     */
    public Predicate<String> getPropagatedHeaderFilter() {
        return propagatedHeaderFilter;
    }

    /**
     * @return the configured traceable header filter.
     */
    public Predicate<String> getTraceableHeaderFilter() {
        return traceableHeaderFilter;
    }

    public Predicate<String> getPropertiesHeaderFilter() {
        return propertiesHeaderFilter;
    }

    /**
     * Gets the consume information extracted out of all the parameters configured.
     */
    public ConsumeInformation getConsumeInfo() {
        return consumeInfo;
    }

    public static class ConsumePropertiesBuilder {

        @JsonProperty
        private String name;

        @JsonProperty
        private FailureBehavior failureBehavior;

        @JsonProperty
        private Supplier<Boolean> cancellationSource;

        @JsonProperty
        private Predicate<Message> filter;

        @JsonProperty
        private PropagatableHeader propagatedHeaderFilter;

        @JsonProperty
        private TraceableHeader traceableHeaderFilter;

        @JsonProperty
        private PropertiesHeader propertiesHeaderFilter;

        @JsonProperty
        private TraceHeaders traceHeaders;

        @JsonProperty
        private OperationHeaders operationHeaders;

        @JsonProperty
        private Function<Message.Metadata, Optional<String>> partitionId;

        @JsonProperty
        private int parallelismFactor;

        public ConsumePropertiesBuilder() {
            name = "";
            failureBehavior = Settings.getInstance().getDefaultFailureBehavior();
            cancellationSource = () -> false;
            filter = message -> true;

            propagatedHeaderFilter = NO_PROPAGATION_HEADER_FILTER;
            traceableHeaderFilter = NO_TRACEABLE_HEADER_FILTER;
            propertiesHeaderFilter = NO_PROPERTIES_HEADER_FILTER;

            traceHeaders = PlatformTraceHeaders.getInstance();
            operationHeaders = PlatformOperationHeaders.getInstance();
            partitionId = metadata -> Optional.empty();
            parallelismFactor = 1;
        }

        public ConsumePropertiesBuilder withFailureBehavior(final FailureBehavior failureBehavior) {
            this.failureBehavior = failureBehavior;
            return this;
        }

        public ConsumePropertiesBuilder withName(final String name) {
            this.name = name;
            return this;
        }

        public ConsumePropertiesBuilder withCancellationSource(final Supplier<Boolean> cancellationSource) {
            this.cancellationSource = cancellationSource;
            return this;
        }

        public ConsumePropertiesBuilder withFilter(final Predicate<Message> filter) {
            this.filter = filter;
            return this;
        }

        public ConsumePropertiesBuilder withPropagatedHeaderFilter(final PropagatableHeader propagatedHeaderFilter) {
            this.propagatedHeaderFilter = propagatedHeaderFilter;
            return this;
        }

        public ConsumePropertiesBuilder withTraceableHeaderFilter(final TraceableHeader traceableHeaderFilter) {
            this.traceableHeaderFilter = traceableHeaderFilter;
            return this;
        }

        public ConsumePropertiesBuilder withPropertiesHeaderFilter(final PropertiesHeader propertiesHeaderFilter) {
            this.propertiesHeaderFilter = propertiesHeaderFilter;
            return this;
        }

        public ConsumePropertiesBuilder withTraceHeaders(final TraceHeaders traceHeaders) {
            this.traceHeaders = traceHeaders;
            return this;
        }

        public ConsumePropertiesBuilder withOperationHeaders(final OperationHeaders operationHeaders) {
            this.operationHeaders = operationHeaders;
            return this;
        }

        public ConsumePropertiesBuilder withPartitionId(final Function<Message.Metadata, Optional<String>> partitionId) {
            this.partitionId = partitionId;
            return this;
        }

        public ConsumePropertiesBuilder withParallelismFactor(final int parallelismFactor) {
            this.parallelismFactor = parallelismFactor;
            return this;
        }

        public ConsumeProperties build() {
            return new ConsumeProperties(
                    name,
                    failureBehavior,
                    filter,
                    cancellationSource,
                    propagatedHeaderFilter,
                    traceableHeaderFilter,
                    propertiesHeaderFilter,
                    traceHeaders,
                    operationHeaders,
                    partitionId,
                    parallelismFactor
            );
        }
    }
}
