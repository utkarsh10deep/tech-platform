package com.flexiwms.platform.infrastructure.operation.read;

import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationProperties;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.headers.PlatformOperationHeaders;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;
import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;

import static com.google.common.base.Preconditions.checkNotNull;

public final class ReadProperties extends OperationProperties {

    private final RetryPolicy retryPolicy;
    private final ReadInformation readInfo;

    public static final ReadProperties EMPTY = new ReadPropertiesBuilder().build();

    public ReadProperties(final String name,
                          final RetryPolicy retryPolicy,
                          final TraceHeaders traceHeaders,
                          final OperationHeaders operationHeaders) {
        super(name, traceHeaders, operationHeaders);
        checkNotNull(retryPolicy);
        checkNotNull(traceHeaders);
        checkNotNull(operationHeaders);

        this.retryPolicy = retryPolicy;
        this.readInfo = new ReadInformation(traceHeaders, operationHeaders);
    }

    public RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }

    public ReadInformation getReadInfo() {
        return readInfo;
    }

    public static class ReadPropertiesBuilder {

        private String name;
        private RetryPolicy retryPolicy;
        private TraceHeaders traceHeaders;
        private OperationHeaders operationHeaders;

        public ReadPropertiesBuilder() {
            name = "";
            retryPolicy = RetryPolicy.NONE;
            traceHeaders = PlatformTraceHeaders.getInstance();
            operationHeaders = PlatformOperationHeaders.getInstance();
        }

        public ReadPropertiesBuilder withName(final String name) {
            this.name = name;
            return this;
        }

        public ReadPropertiesBuilder withRetryPolicy(final RetryPolicy retryPolicy) {
            this.retryPolicy = retryPolicy;
            return this;
        }

        public ReadPropertiesBuilder withTraceHeaders(final TraceHeaders traceHeaders) {
            this.traceHeaders = traceHeaders;
            return this;
        }

        public ReadPropertiesBuilder withOperationHeaders(final OperationHeaders operationHeaders) {
            this.operationHeaders = operationHeaders;
            return this;
        }

        public ReadProperties build() {
            return new ReadProperties(name, retryPolicy, traceHeaders, operationHeaders);
        }
    }
}
