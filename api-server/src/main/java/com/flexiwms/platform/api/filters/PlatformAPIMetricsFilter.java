package com.flexiwms.platform.api.filters;


import com.flexiwms.platform.infrastructure.metrics.MetricsCollector;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.APICallMetrics;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.resources.http.HttpMethod;
import com.flexiwms.platform.quiver.api.config.QuiverAPISettings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Priority;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.ext.Provider;
import java.io.IOException;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import static com.flexiwms.platform.infrastructure.utils.DateTimeUtil.nanoTimeToStr;
import static com.flexiwms.platform.api.filters.ContextKeys.BYPASS_METRICS;
import static com.flexiwms.platform.api.filters.FilterPriorities.PRE_AUTHENTICATION;
import static com.flexiwms.platform.api.tracing.APIHeaders.ELAPSED_TIME;
import static com.flexiwms.platform.api.tracing.APIHeaders.RECEIVED_TIME;
import static com.flexiwms.platform.api.tracing.APIHeaders.REQUEST_TIME;

@Provider
@Priority(PRE_AUTHENTICATION)
public class PlatformAPIMetricsFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger log = LogManager.getLogger(PlatformAPIMetricsFilter.class);
    public static final int NO_PROCESSING = 0;
    private static final String OPERATION_CONTEXT = "OperationContext";

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        log.debug("Starting metrics measurement");
        ContextTimeKeeper.setTimes(requestContext);
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) throws IOException {
        final var operationContext = (OperationContext) requestContext.getProperty(OPERATION_CONTEXT);
        log.debug("Recording metrics");
        recordMetrics(requestContext, responseContext, operationContext);
    }

    private void recordMetrics(final ContainerRequestContext requestContext,
                               final ContainerResponseContext responseContext,
                               final OperationContext operationContext) {
        final long responseTime = getResponseTime(ContextTimeKeeper.getReceivedTime(requestContext));
        final var path = removeTrailingSlash(requestContext.getUriInfo().getAbsolutePath().getPath());
        if (bypass(operationContext, path)) {
            log.debug("Metrics will not be recorded because the bypass condition was met");
            return;
        }

        responseContext.getHeaders().add(ELAPSED_TIME, nanoTimeToStr(responseTime));
        APICallMetrics apiMetrics = APICallMetrics.create();
        apiMetrics.setApiReceivedTime(ContextTimeKeeper.getRequestTime(requestContext));
        apiMetrics.setTotalTime(responseTime);
        apiMetrics.setEndPoint(path);
        apiMetrics.setHttpMethod(HttpMethod.resolve(requestContext.getMethod()));
        final var status = responseContext.getStatus();
        apiMetrics.setHttpStatus(status);
        apiMetrics.setTraceInfo(operationContext.getTraceInfo());

        MetricsCollector.getInstance().recordAPIMetrics(apiMetrics);
    }

    private boolean bypass(final OperationContext operationContext,
                           final String path) {
        return QuiverAPISettings.getInstance().getBypassPaths().contains(path) ||
                Optional.ofNullable((Boolean) operationContext.getProperty(BYPASS_METRICS)).orElse(false);
    }

    private long getResponseTime(final String requestStartTime) {
        if (Objects.isNull(requestStartTime)) return NO_PROCESSING;
        final var requestProcessingTime = System.nanoTime();
        return requestProcessingTime - Long.parseLong(requestStartTime);
    }

    private String removeTrailingSlash(String path) {
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    static class ContextTimeKeeper {

        private ContextTimeKeeper() {
            throw new UnsupportedOperationException("Static member Utility class, can't be instantiated");
        }

        public static void setTimes(ContainerRequestContext context) {
            final var receivedTimeInNano = System.nanoTime();
            final var receivedDate = Instant.ofEpochMilli(System.currentTimeMillis()).toString();

            context.setProperty(RECEIVED_TIME, String.valueOf(receivedTimeInNano));
            context.setProperty(REQUEST_TIME, receivedDate);
        }

        public static String getReceivedTime(ContainerRequestContext context) {
            return (String) context.getProperty(RECEIVED_TIME);
        }

        public static String getRequestTime(ContainerRequestContext context) {
            return (String) context.getProperty(REQUEST_TIME);
        }
    }
}
