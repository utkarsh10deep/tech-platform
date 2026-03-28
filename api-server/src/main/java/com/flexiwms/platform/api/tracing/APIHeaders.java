package com.flexiwms.platform.api.tracing;


import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationInfo;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;
import com.flexiwms.platform.infrastructure.tracing.TraceInfo;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.flexiwms.platform.platform.api.config.PlatformAPISettings;
import org.apache.commons.lang.StringEscapeUtils;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

import javax.ws.rs.core.MultivaluedMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public class APIHeaders {

    public static final String RECEIVED_TIME = "api-received-time";
    public static final String X_REQUEST_ID = "x-request-id";
    public static final String REQUEST_TIME = "request-time";
    public static final String ELAPSED_TIME = "elapsed-time";

    private final TraceHeaders traceHeaders;
    private final OperationHeaders operationHeaders;

    public APIHeaders() {
        traceHeaders = PlatformAPISettings.getInstance().getTraceHeaders();
        operationHeaders = PlatformAPISettings.getInstance().getOperationHeaders();
    }

    private Optional<String> extractHeader(final MultivaluedMap<String, String> headers,
                                           final String key) {
        return Optional
                .ofNullable(headers.get(key))
                .map(this::sanitize)
                .flatMap(Stream::findFirst);
    }

    private Stream<String> sanitize(final List<String> headerValues) {
        return headerValues
                .stream()
                .filter(s -> !Objects.isNull(s))
                .map(StringEscapeUtils::escapeHtml)
                .map(StringEscapeUtils::escapeJavaScript)
                .map(StringEscapeUtils::escapeSql)
                .map(s -> Jsoup.clean(s, Safelist.basic()));
    }

    public String getParentId(MultivaluedMap<String, String> headers) {
        return extractHeader(headers, traceHeaders.getParentIdKey()).orElse(null);
    }

    public String getTraceId(MultivaluedMap<String, String> headers) {
        return extractHeader(headers, traceHeaders.getTraceIdKey())
                .orElseGet(() ->
                        extractHeader(headers, X_REQUEST_ID)
                                .orElseGet(UUIDUtil::newUUIDWithoutDashes));
    }

    public String getSpanId(MultivaluedMap<String, String> headers) {
        return extractHeader(headers, traceHeaders.getTraceIdKey())
                .map(traceId ->
                        extractHeader(headers, traceHeaders.getSpanIdKey())
                                .orElseGet(UUIDUtil::newUUIDWithoutDashes))
                .orElseGet(() ->
                        extractHeader(headers, X_REQUEST_ID)
                                .map(traceId ->
                                        extractHeader(headers, traceHeaders.getSpanIdKey())
                                                .orElseGet(UUIDUtil::newUUIDWithoutDashes))
                                .orElseGet(UUIDUtil::newUUIDWithoutDashes));
    }

    public TraceInfo createTraceInfo(final MultivaluedMap<String, String> headers) {
        return new TraceInfo()
                .setTraceId(getTraceId(headers))
                .setSpanId(getSpanId(headers))
                .setParentId(getParentId(headers));
    }

    public OperationInfo createOperationInfo(final MultivaluedMap<String, String> headers) {
        return new OperationInfo()
                .setOperationName(extractHeader(headers, operationHeaders.getOperationNameKey()).orElse(null))
                .setHostName(extractHeader(headers, operationHeaders.getHostNameKey()).orElse(null))
                .setProducerName(extractHeader(headers, operationHeaders.getProducerNameKey()).orElse(null))
                .setTimestamp(
                        extractHeader(headers, operationHeaders.getTimestampKey())
                                .map(DateTimeUtil::fromString)
                                .orElse(DateTimeUtil.getUtcNow()));
    }
}
