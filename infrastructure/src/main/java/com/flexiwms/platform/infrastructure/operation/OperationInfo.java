package com.flexiwms.platform.infrastructure.operation;

import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;

import java.time.ZonedDateTime;

public class OperationInfo {

    private String operationName;
    private String hostName;
    private String producerName;
    private ZonedDateTime timestamp;

    public OperationInfo() {
        reset();
    }

    public String getOperationName() {
        return operationName;
    }

    public OperationInfo setOperationName(final String operationName) {
        this.operationName = operationName == null ? "" : operationName;
        return this;
    }

    public String getHostName() {
        return hostName;
    }

    public OperationInfo setHostName(final String hostName) {
        this.hostName = hostName == null ? "" : hostName;
        return this;
    }

    public String getProducerName() {
        return producerName;
    }

    public OperationInfo setProducerName(final String producerName) {
        this.producerName = producerName == null ? "" : producerName;
        return this;
    }

    public ZonedDateTime getTimestamp() {
        return timestamp;
    }

    public OperationInfo setTimestamp(final ZonedDateTime timestamp) {
        this.timestamp = timestamp;
        return this;
    }

    public String getTimestampFormatted() {
        return timestamp == null ? "" : DateTimeUtil.to8601String(timestamp);
    }

    @Override
    public String toString() {
        final var sb = new StringBuilder("{");
        sb.append("operationName=").append(operationName).append(", ");
        sb.append("hostName=").append(hostName).append(", ");
        sb.append("producerName=").append(producerName).append("");
        sb.append("}");
        return sb.toString();
    }

    public void reset() {
        operationName = "";
        hostName = "";
        producerName = "";
        timestamp = DateTimeUtil.getDefault();
    }
}
