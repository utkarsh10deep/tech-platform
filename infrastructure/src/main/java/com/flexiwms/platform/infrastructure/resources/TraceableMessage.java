package com.flexiwms.platform.infrastructure.resources;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationInfo;
import com.flexiwms.platform.infrastructure.tracing.TraceInfo;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.IsolationBoundaryTag;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.google.common.base.Strings;

import java.util.Map;
import java.util.Optional;

public interface TraceableMessage {
    void setHeader(String key, Object value);

    Map<String, Object> getHeaders();

    default void extractHeadersFromMessage(final Message message, final TraceHeaders traceHeaders, final OperationHeaders operationHeaders) {
        insertTraceHeaders(message.getTraceInfo(), traceHeaders);
        insertOperationHeaders(message.getOperationInfo(), operationHeaders);
        message.getMetadata().forEach(this::setHeader);

        IsolationBoundaryTag isolationBoundaryTag = Settings.getInstance().getIsolationBoundaryTag();
        if(isolationBoundaryTag != null && isolationBoundaryTag.getValue() != null) {
            setHeader(isolationBoundaryTag.getKey(), isolationBoundaryTag.getValue());
        }
    }

    default void addHeadersIntoMessage(final Message message, final TraceHeaders traceHeaders, final OperationHeaders operationHeaders, final Map<String,String> staticHeaders) {
        final var headers = getHeaders();
        final var metadata = message.getMetadata();
        final var traceInfo = message.getTraceInfo();
        final var operationInfo = message.getOperationInfo();
        if(null != staticHeaders) {
            metadata.putAll(staticHeaders);
        }

        extractIntoTraceInfo(traceInfo, traceHeaders, headers);
        extractIntoOperationInfo(operationInfo, operationHeaders, headers);
        message.setId(Strings.isNullOrEmpty(traceInfo.getSpanId()) ? UUIDUtil.newUUIDWithoutDashes() : traceInfo.getSpanId());
        message.setTimestamp(operationInfo.getTimestamp());
    }

    private void extractIntoTraceInfo (final TraceInfo traceInfo, final TraceHeaders traceHeaders, final Map<String,Object> headerMap) {
        traceInfo
                .setParentId(ofNullableToString(headerMap.remove(traceHeaders.getParentIdKey())))
                .setSpanId(ofNullableToString(headerMap.remove(traceHeaders.getSpanIdKey())))
                .setTraceId(ofNullableToString(headerMap.remove(traceHeaders.getTraceIdKey())));
    }

    private void extractIntoOperationInfo (final OperationInfo operationInfo, final OperationHeaders operationHeaders, final Map<String,Object> headers) {
        operationInfo
                .setOperationName(ofNullableToString(headers.remove(operationHeaders.getOperationNameKey())))
                .setHostName(ofNullableToString(headers.remove(operationHeaders.getHostNameKey())))
                .setProducerName(ofNullableToString(headers.remove(operationHeaders.getProducerNameKey())))
                .setTimestamp(
                        Optional.ofNullable(headers.remove(operationHeaders.getTimestampKey()))
                                .map(v -> DateTimeUtil.fromString(ofNullableToString(v)))
                                .orElseGet(DateTimeUtil::getDefault));

    }

    private void insertTraceHeaders(final TraceInfo traceInfo, final TraceHeaders traceHeaders) {
        setHeader(traceHeaders.getParentIdKey(), traceInfo.getParentId());
        setHeader(traceHeaders.getSpanIdKey(), traceInfo.getSpanId());
        setHeader(traceHeaders.getTraceIdKey(), traceInfo.getTraceId());
    }

    private void insertOperationHeaders(final OperationInfo operationInfo, final OperationHeaders operationHeaders) {
        setHeader(operationHeaders.getOperationNameKey(), operationInfo.getOperationName());
        setHeader(operationHeaders.getHostNameKey(), operationInfo.getHostName());
        setHeader(operationHeaders.getProducerNameKey(), operationInfo.getProducerName());
        setHeader(operationHeaders.getTimestampKey(), DateTimeUtil.toString(operationInfo.getTimestamp()));
    }

    default byte[] ofNullable(final Object value) {
        return value == null ? null : value.toString().getBytes();
    }

    default byte[] ofNullable(final String value) {
        return value == null ? null : value.getBytes();
    }
    default String ofNullableToString(final Object value) {
        return value == null ? null : value.toString();
    }
    default String ofNullable(final byte[] value) {
        return value == null ? null : new String(value);
    }
}
