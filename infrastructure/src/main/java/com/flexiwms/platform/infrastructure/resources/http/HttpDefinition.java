package com.flexiwms.platform.infrastructure.resources.http;

import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class HttpDefinition implements ResourceDefinition {

    private static final String METHOD = "method";
    private static final String TIMEOUT_MS = "timeoutms";
    private static final String READ_TIMEOUT_MS = "readtimeoutms";
    private static final String HEADERS = "headers";
    private static final String VALIDATE_HOST_NAME = "validateHostName";
    private static final String AUTHENTICATION = "auth";

    private static final HashSet<String> caseInsensitiveFields =
            Stream.of(METHOD, TIMEOUT_MS, HEADERS, AUTHENTICATION)
                    .collect(Collectors.toCollection(HashSet::new));

    private static final String ROW_DELIMITER = ";";
    private static final String PAIR_DELIMITER = ":";

    static {
        ResourceRegistry.registerOperation(HttpDefinition.class, HttpOperations::new);
    }

    private final String host;
    private final String uri;
    private final String method;
    private final Integer timeoutMs;
    private final Integer readTimeoutMs;
    private final Map<String, String> headers;
    private final String authentication;
    private final boolean validateHostName;

    private HttpDefinition(final String host,
                           final String uri,
                           final String method,
                           final Integer timeoutMs,
                           final Integer readTimeoutMs,
                           final Map<String, String> headers,
                           final String authentication,
                           final boolean validateHostName) {
        this.host = host;
        this.uri = uri;
        this.method = method == null ? null : method.toUpperCase();
        this.timeoutMs = timeoutMs;
        this.readTimeoutMs = readTimeoutMs;
        this.headers = headers;
        this.authentication = authentication;
        this.validateHostName = validateHostName;
    }

    public static HttpDefinition parse(final String uriString) throws URISyntaxException {
        final var uri = new URI(uriString);
        final var parameters = ResourceUtil.extractParameters(uriString, caseInsensitiveFields);

        final var method = Optional.ofNullable(parameters.remove(METHOD))
                .orElseThrow(() -> new RuntimeException("Parameter " + METHOD + " is required"));

        final var timeoutMs = Optional.ofNullable(parameters.remove(TIMEOUT_MS))
                .map(Integer::parseInt)
                .orElse(5000);

        final var readTimeoutMs = Optional.ofNullable(parameters.remove(READ_TIMEOUT_MS))
                .map(Integer::parseInt)
                .orElse(10000);

        final var rawHeaders = Optional.ofNullable(parameters.remove(HEADERS))
                .orElse("");

        final var authentication = Optional.ofNullable(parameters.remove(AUTHENTICATION))
                .orElse("");

        final var headers = ResourceUtil.delimitedParameterToMap(
                ROW_DELIMITER,
                PAIR_DELIMITER,
                rawHeaders
        );

        final var validateHostName = Optional.ofNullable(parameters.remove(VALIDATE_HOST_NAME))
                .map(Boolean::parseBoolean)
                .orElse(Boolean.TRUE);

        String updatedUri;
        if (uri.getPort() == -1) {
            updatedUri = ResourceUtil.buildUri(
                    uri.getScheme(),
                    uri.getHost() + uri.getPath(),
                    parameters
            ).toString();
        } else {
            updatedUri = ResourceUtil.buildUri(
                    uri.getScheme(),
                    uri.getHost() + ":" + uri.getPort() + uri.getPath(),
                    parameters
            ).toString();
        }

        return new HttpDefinition(
                uri.getHost(),
                updatedUri,
                method,
                timeoutMs,
                readTimeoutMs,
                headers,
                authentication,
                validateHostName
        );
    }

    @Override
    public String getIdentifier() {
        return this.getHost();
    }

    @Override
    public String getScheme() {
        return URI.create(this.uri).getScheme();
    }

    @Override
    public String getUri() {
        return this.uri;
    }

    public String getMethod() {
        return method;
    }

    public Integer getTimeoutMs() {
        return timeoutMs;
    }

    public Integer getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public String getHost() {
        return host;
    }

    public String getAuthentication() {
        return authentication;
    }

    public boolean validateHostName() {
        return validateHostName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HttpDefinition that = (HttpDefinition) o;
        return validateHostName == that.validateHostName
                && Objects.equals(host, that.host)
                && Objects.equals(uri, that.uri)
                && Objects.equals(method, that.method)
                && Objects.equals(timeoutMs, that.timeoutMs)
                && Objects.equals(readTimeoutMs, that.readTimeoutMs)
                && Objects.equals(headers, that.headers)
                && Objects.equals(authentication, that.authentication);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                host,
                uri,
                method,
                timeoutMs,
                readTimeoutMs,
                headers,
                authentication,
                validateHostName
        );
    }
}