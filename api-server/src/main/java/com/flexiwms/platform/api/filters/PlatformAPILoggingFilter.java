package com.flexiwms.platform.api.filters;


import com.flexiwms.platform.api.resource.FilterUtil;
import io.netty.handler.codec.http.HttpResponseStatus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.glassfish.jersey.logging.LoggingFeature;
import org.glassfish.jersey.message.internal.ReaderWriter;

import javax.annotation.Priority;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.core.MultivaluedMap;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

import static com.flexiwms.platform.api.tracing.APIHeaders.ELAPSED_TIME;
import static javax.ws.rs.Priorities.USER;

@Priority(USER)
public class PlatformAPILoggingFilter extends LoggingFeature implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger log = LogManager.getLogger(PlatformAPILoggingFilter.class);
    private static final List<String> MASKED = Arrays.asList("XXXX");

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        final var requestReceivedTime = System.nanoTime();
        var headers = requestContext.getHeaders();

        maskAuthFromHeaders(headers);

        log.debug("HTTP REQUEST: {}", () -> {
            requestContext.getHeaders().add("request-time", String.valueOf(requestReceivedTime));
            return "User: " + (requestContext.getSecurityContext().getUserPrincipal() == null ? "unknown"
                    : requestContext.getSecurityContext().getUserPrincipal()) +
                    " - Path: " + requestContext.getUriInfo().getPath() +
                    " - Headers: " + headers +
                    " - Entity: " + getEntityBody(requestContext) +
                    " - Request Received Time: " + requestReceivedTime;
        });
    }

    private void maskAuthFromHeaders(MultivaluedMap<String, String> headers) {
        headers.replace("Authorization", MASKED);
    }

    private String getEntityBody(ContainerRequestContext requestContext) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        InputStream in = requestContext.getEntityStream();

        final StringBuilder b = new StringBuilder();
        try {
            ReaderWriter.writeTo(in, out);

            byte[] requestEntity = out.toByteArray();
            if (requestEntity.length == 0) {
                b.append("\n");
            } else {
                b.append(new String(requestEntity)).append("\n");
            }
            requestContext.setEntityStream(new ByteArrayInputStream(requestEntity));

        } catch (IOException ex) {
            log.error(ex);
        }
        return b.toString();
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) throws IOException {
        if (FilterUtil.bypassCheck(requestContext)) {
            return;
        }

        log.debug("HTTP RESPONSE: {}", () -> {
            StringBuilder sb = new StringBuilder();
            sb.append("Header: ").append(responseContext.getHeaders());
            final var entity = responseContext.getEntity();
            if (entity != null) {
                sb.append(" - Entity: ").append(entity);
            }

            if (responseContext.getStatus() == HttpResponseStatus.OK.code()) {
                final var responseTime = responseContext.getHeaders().getFirst(ELAPSED_TIME);
                if (responseTime != null) {
                    sb.append(" - Response Time: ").append(responseTime);
                }
            }
            return sb.toString();
        });
    }
}
