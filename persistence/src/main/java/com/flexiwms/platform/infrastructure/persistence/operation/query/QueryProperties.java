package com.flexiwms.platform.infrastructure.persistence.operation.query;


import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationProperties;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.headers.PlatformOperationHeaders;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;
import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;

import static com.google.common.base.Preconditions.checkNotNull;

public final class QueryProperties extends OperationProperties {

    private final RetryPolicy retryPolicy;
    private final QueryInformation queryInfo;

    public static final QueryProperties EMPTY = new QueryPropertiesBuilder().build();

    public QueryProperties(final String name,
                           final RetryPolicy retryPolicy,
                           final TraceHeaders traceHeaders,
                           final OperationHeaders operationHeaders) {
        super(name, traceHeaders, operationHeaders);

        checkNotNull(retryPolicy);
        this.retryPolicy = retryPolicy;
        this.queryInfo = new QueryInformation(traceHeaders, operationHeaders);
    }

    public RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }

    public QueryInformation getQueryInfo() {
        return queryInfo;
    }

    public static class QueryPropertiesBuilder {

        private String name;
        private RetryPolicy retryPolicy;
        private TraceHeaders traceHeaders;
        private OperationHeaders operationHeaders;

        public QueryPropertiesBuilder() {
            name = "";
            retryPolicy = RetryPolicy.NONE;
            traceHeaders = PlatformTraceHeaders.getInstance();
            operationHeaders = PlatformOperationHeaders.getInstance();
        }

        public QueryProperties.QueryPropertiesBuilder withName(final String name) {
            this.name = name;
            return this;
        }

        public QueryProperties.QueryPropertiesBuilder withRetryPolicy(final RetryPolicy retryPolicy) {
            this.retryPolicy = retryPolicy;
            return this;
        }

        public QueryProperties.QueryPropertiesBuilder withTraceHeaders(final TraceHeaders traceHeaders) {
            this.traceHeaders = traceHeaders;
            return this;
        }

        public QueryProperties.QueryPropertiesBuilder withOperationHeaders(final OperationHeaders operationHeaders) {
            this.operationHeaders = operationHeaders;
            return this;
        }

        public QueryProperties build() {
            return new QueryProperties(name, retryPolicy, traceHeaders, operationHeaders);
        }
    }
}
