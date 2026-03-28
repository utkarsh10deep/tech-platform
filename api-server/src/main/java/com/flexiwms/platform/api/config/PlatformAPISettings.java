package com.flexiwms.platform.api.config;

import com.flexiwms.platform.infrastructure.healthcheck.Configuration;
import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.headers.PlatformOperationHeaders;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;
import com.flexiwms.platform.infrastructure.tracing.headers.W3CTraceHeaders;
import org.apache.commons.lang.StringEscapeUtils;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

import javax.ws.rs.core.MultivaluedMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.DEFAULT_HEALTH_ENDPOINT;

public class PlatformAPISettings {

    private static PlatformAPISettings instance = new PlatformAPISettings();
    private Supplier<Boolean> apiHealthFun;
    private boolean isHealthCheckEnabled;

    private AuthorizationContext authorizationContext;

    private TraceHeaders traceHeaders = W3CTraceHeaders.getInstance();
    private OperationHeaders operationHeaders = PlatformOperationHeaders.getInstance();
    private final List<String> bypassPaths = new ArrayList<>();
    private Predicate<String> propagatedHeaderFilter;

    private Predicate<String> traceableHeaderFilter;
    private Predicate<String> propertiesHeaderFilter;

    private PlatformAPISettings() {
        this.apiHealthFun = () -> Boolean.TRUE;
        this.authorizationContext = () -> false;
        this.isHealthCheckEnabled = false;

        bypassPaths.add(DEFAULT_HEALTH_ENDPOINT);
        bypassPaths.add("/swagger");
        bypassPaths.add("/swagger.json");
        bypassPaths.add("/swagger.yaml");
    }

    public static PlatformAPISettings getInstance() {
        return instance;
    }

    public Supplier<Boolean> getApiHealthFun() {
        return apiHealthFun;
    }

    public PlatformAPISettings setApiHealthFun(Supplier<Boolean> apiHealthy) {
        this.apiHealthFun = apiHealthy;
        return this;
    }

    public AuthorizationContext getAuthorizationContext() {
        return authorizationContext;
    }

    public PlatformAPISettings setAuthorizationContext(AuthorizationContext authorizationContext) {
        this.authorizationContext = authorizationContext;
        return this;
    }

    public boolean isHealthCheckEnabled() {
        return isHealthCheckEnabled || Boolean.getBoolean(Configuration.getHealthServerEnabled());
    }

    public PlatformAPISettings setHealthCheckEnabled(boolean healthCheckEnabled) {
        isHealthCheckEnabled = healthCheckEnabled;
        return this;
    }

    public TraceHeaders getTraceHeaders() {
        return traceHeaders;
    }

    public PlatformAPISettings setTraceHeaders(final TraceHeaders headers) {
        traceHeaders = headers;
        return this;
    }

    public OperationHeaders getOperationHeaders() {
        return operationHeaders;
    }

    public PlatformAPISettings setOperationHeaders(final OperationHeaders headers) {
        operationHeaders = headers;
        return this;
    }

    public List<String> getBypassPaths() {
        return bypassPaths;
    }

    public Predicate<String> getTraceableHeaderFilter() {
        return traceableHeaderFilter;
    }

    public Predicate<String> getPropertiesHeaderFilter() {
        return propertiesHeaderFilter;
    }

    public Map<String, Object> assignTraceableHeaderFilter(MultivaluedMap<String, String> headers) {
        return getFilteredHeadersMap(headers, traceableHeaderFilter);
    }

    public Map<String, Object> assignPropertiesHeaderFilter(MultivaluedMap<String, String> headers) {
        return getFilteredHeadersMap(headers, propertiesHeaderFilter);
    }

    public PlatformAPISettings setTraceableHeaders(final Predicate<String> traceableHeaderFilter) {
        this.traceableHeaderFilter = traceableHeaderFilter;
        return this;
    }

    public PlatformAPISettings setPropertiesHeaders(final Predicate<String> propertiesHeaderFilter) {
        this.propertiesHeaderFilter = propertiesHeaderFilter;
        return this;
    }

    public Predicate<String> getPropagatedHeaderFilter() {
        return propagatedHeaderFilter;
    }

    public Map<String, Object> getPropagatedHeaders(MultivaluedMap<String, String> headers) {
        return getFilteredHeadersMap(headers, propagatedHeaderFilter);
    }

    public PlatformAPISettings setPropagatedHeaders(final Predicate<String> propagatedHeaderFilter) {
        this.propagatedHeaderFilter = propagatedHeaderFilter;
        return this;
    }

    private Map<String, Object> getFilteredHeadersMap(MultivaluedMap<String, String> headers,
                                                      Predicate<String> filter) {
        var filteredHeaders = new HashMap<String, Object>();
        if (filter != null) {
            for (var entry : headers.entrySet()) {
                if (filter.test(entry.getKey())) {
                    filteredHeaders.put(entry.getKey(), extractHeaderValue(entry.getValue()));
                }
            }
        }
        return filteredHeaders;
    }

    private String extractHeaderValue(final List<String> headerValues) {
        return Optional
                .ofNullable(headerValues)
                .map(this::sanitize)
                .flatMap(Stream::findFirst)
                .orElse(null);
    }

    private Stream<String> sanitize(final List<String> headerValues) {
        return headerValues
                .stream()
                .filter(Objects::nonNull)
                .map(StringEscapeUtils::escapeHtml)
                .map(StringEscapeUtils::escapeJavaScript)
                .map(StringEscapeUtils::escapeSql)
                .map(s -> Jsoup.clean(s, Safelist.basic()));
    }
}
