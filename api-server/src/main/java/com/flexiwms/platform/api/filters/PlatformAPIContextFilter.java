package com.flexiwms.platform.api.filters;


import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.OperationContextPool;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.api.config.PlatformAPISettings;
import com.flexiwms.platform.api.resource.FilterUtil;
import com.flexiwms.platform.api.tracing.APIHeaders;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Priority;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.container.PreMatching;
import javax.ws.rs.ext.Provider;
import java.io.IOException;

import static com.flexiwms.platform.api.filters.ContextKeys.OPERATION_CONTEXT;
import static com.flexiwms.platform.api.filters.ContextKeys.OPERATION_INFO;
import static com.flexiwms.platform.api.filters.FilterPriorities.ENTRY_AND_EXIT;

@Provider
@PreMatching
@Priority(ENTRY_AND_EXIT)
public class PlatformAPIContextFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger log = LogManager.getLogger(PlatformAPIContextFilter.class);
    private static final String PATH = "path";
    private final APIHeaders apiHeaders;

    public PlatformAPIContextFilter() {
        this.apiHeaders = new APIHeaders();
    }

    @Override
    public void filter(final ContainerRequestContext requestContext) throws IOException {
        log.debug("Setting up operation context");

        final var headers = requestContext.getHeaders();
        final var traceInfo = apiHeaders.createTraceInfo(headers);
        final var operationInfo = apiHeaders.createOperationInfo(headers);
        final var operationContext = OperationContextPool.create();
        final var path = requestContext.getUriInfo().getPath();

        operationContext
                .addAdditionalTrace(PATH, path)
                .getTraceInfo()
                .setTraceId(traceInfo.getTraceId())
                .setParentId(traceInfo.getParentId())
                .setSpanId(traceInfo.getSpanId());

        operationContext.addProperty(OperationContext.CONSUMED_MESSAGE_ID, traceInfo.getSpanId());
        operationContext.addPropagatedProperties(PlatformAPISettings.getInstance().getPropagatedHeaders(headers));

        operationContext.addAdditionalTrace(PlatformAPISettings.getInstance().assignTraceableHeaderFilter(headers));
        operationContext.addProperties(PlatformAPISettings.getInstance().assignPropertiesHeaderFilter(headers));

        requestContext.setProperty(OPERATION_CONTEXT, operationContext);
        requestContext.setProperty(OPERATION_INFO, operationInfo);

        operationContext.apply();
    }

    @Override
    public void filter(final ContainerRequestContext requestContext,
                       final ContainerResponseContext responseContext) throws IOException {

        if (FilterUtil.bypassCheck(requestContext)) {
            return;
        }

        final var operationContext = (OperationContext) requestContext.getProperty(OPERATION_CONTEXT);
        final var responseHeaders = responseContext.getHeaders();
        final var traceHeaders = PlatformAPISettings.getInstance().getTraceHeaders();
        final var operationHeaders = PlatformAPISettings.getInstance().getOperationHeaders();
        final var traceInfo = operationContext.getTraceInfo();
        final var propagatedHeaders = operationContext.getPropagatedProperties();

        responseHeaders.add(traceHeaders.getTraceIdKey(), traceInfo.getTraceId());
        responseHeaders.add(traceHeaders.getSpanIdKey(), traceInfo.getSpanId());
        responseHeaders.add(traceHeaders.getParentIdKey(), traceInfo.getParentId());
        responseHeaders.add(operationHeaders.getOperationNameKey(), requestContext.getUriInfo().getPath());
        responseHeaders.add(operationHeaders.getHostNameKey(), Settings.getInstance().getHostName());
        responseHeaders.add(operationHeaders.getProducerNameKey(), Settings.getInstance().getAppName());
        responseHeaders.add(operationHeaders.getTimestampKey(), DateTimeUtil.getUtcNow());

        for (var entry : propagatedHeaders.entrySet()) {
            responseHeaders.add(entry.getKey(), entry.getValue());
        }

        log.debug("Tearing down operation context");
        operationContext.dispose();
    }
}
