package com.flexiwms.platform.infrastructure.data;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.OperationInfo;
import com.flexiwms.platform.infrastructure.tracing.TraceInfo;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;
import com.google.common.base.Strings;

import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Message extends ObjectPoolItemBookKeeping implements ObjectPool.ObjectPoolItem<Message> {

    private final Metadata metadata;
    private final TraceInfo traceInfo;
    private final OperationInfo operationInfo;
    private String id;
    private String name;
    private Object data;
    private volatile boolean isTypeByteArray;
    private ResourceProperties resourceProperties;
    private ZonedDateTime timestamp;
    private String version;
    private String partitionId;
    private ObjectPool.Disposer<Message> disposer;

    public Message() {
        this.traceInfo = new TraceInfo();
        this.operationInfo = new OperationInfo();
        this.metadata = new Metadata();
        this.isTypeByteArray = true;
        reset();
    }

    public String getId() {
        return id;
    }
    public Message setId(String id) {
        this.id = id;
        this.getTraceInfo().setSpanId(id);
        return this;
    }

    public String getName() {
        return name;
    }

    public Message setName(String name) {
        this.name = name;
        return this;
    }

    public <T> T getData(Class<T> dataType) {
        if(dataType.isInstance(data)) return (T) data;
        else if(isTypeByteArray) return JsonHelper.getInstance().deserializeFromBytes(dataType, (byte[]) data);
        else throw new NonTransientException("Cannot convert data from type " + data.getClass().getName() + " to " + dataType.getName());
    }

    public <T> List<T> getDataAsList(Class<T> elementType) {
        if(data instanceof List<?>) return (List<T>) data;
        else if(isTypeByteArray) return JsonHelper.getInstance().deserializeAsList(elementType, (byte[]) data);
        else throw new NonTransientException("Cannot convert data from type " + data.getClass().getName() + " to List<" + elementType.getName() + ">");
    }

    public byte[] getData() {
        if(isTypeByteArray) return (byte[]) data;
        else return JsonHelper.getInstance().serializeToBytes(data);
    }

    public Message setData(Object data) {
        this.data = data;
        this.isTypeByteArray = data instanceof byte[];
        return this;
    }

    public boolean isTypeByteArray() {
        return isTypeByteArray;
    }

    public Optional<String> getVersion() {
        return Strings.isNullOrEmpty(version) ? Optional.empty() : Optional.of(version);
    }

    public Message setVersion(String version) {
        this.version = version;
        return this;
    }

    public Metadata getMetadata() {
        return metadata;
    }
    public final Message addMetadata(final String key, final Object value) {
        this.metadata.put(key, value);
        return this;
    }

    public final Message addMetadata(final Map<String, Object> metadataMap) {
        this.metadata.putAll(metadataMap);
        return this;
    }

    public ResourceProperties getResourceProperties() {
        return resourceProperties;
    }

    public Message setResourceProperties(ResourceProperties resourceProperties) {
        this.resourceProperties = resourceProperties;
        return this;
    }

    public ZonedDateTime getTimestamp() {
        return timestamp;
    }
    public Message setTimestamp(ZonedDateTime timestamp) {
        this.timestamp = timestamp;
        return this;
    }
    public TraceInfo getTraceInfo() {
        return traceInfo;
    }
    public OperationInfo getOperationInfo() {
        return operationInfo;
    }

    @Override
    public String toString() {
        final var sb = new StringBuilder("{");
        sb.append("\"id\":\"").append(id).append("\",");
        sb.append("\"partitionId\":\"").append(partitionId).append("\",");
        sb.append("\"name\":\"").append(name).append("\",");
        sb.append("\"timestamp\":\"").append(timestamp).append("\",");
        sb.append("\"version\":\"").append(version).append("\",");
        sb.append("\"data\":").append(isTypeByteArray ? "\"<byte array>\"" : data).append(",");
        sb.append("\"isTypeByteArray\":").append(isTypeByteArray).append(",");
        sb.append("\"metadata\":").append(metadata).append(",");
        sb.append("\"traceInfo\":").append(traceInfo).append(",");
        sb.append("\"operationInfo\":").append(operationInfo);
        sb.append("}");
        return sb.toString();
    }

    public Optional<String> getPartitionId() {
        return Optional.ofNullable(this.partitionId);
    }

    public Message setPartitionId(String partitionId) {
        this.partitionId = partitionId;
        return this;
    }

    @Override
    public Message reset() {
        this.id = "";
        this.name = "";
        this.data = null;
        this.isTypeByteArray = true;

        if(this.metadata != null && !this.metadata.isEmpty()) this.metadata.clear();

        this.resourceProperties = null;
        this.timestamp = DateTimeUtil.getDefault();
        this.version = "";
        this.partitionId = null;
        this.traceInfo.reset();
        this.operationInfo.reset();
        return this;
    }

    public void dispose() {
        if(this.disposer != null) {
            this.disposer.dispose(this);
        }
    }

    @Override
    public Message initialize(ObjectPool.Disposer disposer) {
        this.disposer = disposer;
        return this;
    }

    public static class Metadata extends HashMap<String,Object> {
        public String getValueAsString(final String key) { return (get(key) == null ? null : get(key).toString()); }

        public Integer getValueAsInt(final String key) {
            return (get(key) == null ? null : Integer.valueOf(get(key).toString()));
        }

        public Boolean getValueAsBoolean(final String key) {
            return (get(key) == null ? null : Boolean.valueOf(get(key).toString()));
        }

        public ZonedDateTime getValueAsZonedDateTime(final String key) {
            return (get(key) == null ? null : DateTimeUtil.fromString(get(key).toString()));
        }
    }

}
