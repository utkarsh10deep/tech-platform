package com.flexiwms.platform.infrastructure.operation.write;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationProperties;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.headers.PlatformOperationHeaders;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;
import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;

import static com.google.common.base.Preconditions.checkNotNull;

public final class WriteProperties extends OperationProperties {

    private final RetryPolicy retryPolicy;
    private final WriteInformation writeInfo;
    private final boolean generateMessageId;

    public static final WriteProperties EMPTY = new WritePropertiesBuilder().build();

    /**
     * This constructor is solely added to avoid serialization issues.
     * Do not use this for general cases.
     * Use WritePropertiesBuilder instead.
     */
    public WriteProperties() {
        super("", PlatformTraceHeaders.getInstance(), PlatformOperationHeaders.getInstance());
        retryPolicy = RetryPolicy.NONE;
        generateMessageId = true; // DEFAULT always create deterministic message id.
        this.writeInfo = new WriteInformation(
                PlatformTraceHeaders.getInstance(),
                PlatformOperationHeaders.getInstance()
        );
    }

    public WriteProperties(final String name,
                           final RetryPolicy retryPolicy,
                           final TraceHeaders traceHeaders,
                           final OperationHeaders operationHeaders,
                           final boolean generateMessageId) {

        super(name, traceHeaders, operationHeaders);

        checkNotNull(retryPolicy);
        checkNotNull(traceHeaders);
        checkNotNull(operationHeaders);

        this.generateMessageId = generateMessageId;
        this.retryPolicy = retryPolicy;
        this.writeInfo = new WriteInformation(traceHeaders, operationHeaders);
    }

    public RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }

    public WriteInformation getWriteInfo() {
        return writeInfo;
    }

    public boolean getGenerateMessageId() {
        return generateMessageId;
    }

    public static class WritePropertiesBuilder {

        @JsonProperty
        private String name;

        @JsonProperty
        private RetryPolicy retryPolicy;

        @JsonProperty
        private TraceHeaders traceHeaders;

        @JsonProperty
        private OperationHeaders operationHeaders;

        @JsonProperty
        private boolean generateMessageId;

        public WritePropertiesBuilder() {
            name = "";
            retryPolicy = RetryPolicy.NONE;
            traceHeaders = PlatformTraceHeaders.getInstance();
            operationHeaders = PlatformOperationHeaders.getInstance();
            generateMessageId = true; // DEFAULT always create deterministic message id.
        }

        public WritePropertiesBuilder(WriteProperties writeProperties) {
            name = writeProperties.getName();
            retryPolicy = writeProperties.getRetryPolicy();
            traceHeaders = writeProperties.getTraceHeaders();
            operationHeaders = writeProperties.getOperationHeaders();
            generateMessageId = writeProperties.getGenerateMessageId();
        }

        public WriteProperties.WritePropertiesBuilder withName(final String name) {
            this.name = name;
            return this;
        }

        public WriteProperties.WritePropertiesBuilder withRetryPolicy(final RetryPolicy retryPolicy) {
            this.retryPolicy = retryPolicy;
            return this;
        }

        public WriteProperties.WritePropertiesBuilder withTraceHeaders(final TraceHeaders traceHeaders) {
            this.traceHeaders = traceHeaders;
            return this;
        }

        public WriteProperties.WritePropertiesBuilder withOperationHeaders(final OperationHeaders operationHeaders) {
            this.operationHeaders = operationHeaders;
            return this;
        }

        public WriteProperties.WritePropertiesBuilder withGenerateMessageId(final boolean generateMessageId) {
            this.generateMessageId = generateMessageId;
            return this;
        }

        public WriteProperties build() {
            return new WriteProperties(
                    name,
                    retryPolicy,
                    traceHeaders,
                    operationHeaders,
                    generateMessageId
            );
        }
    }
}
