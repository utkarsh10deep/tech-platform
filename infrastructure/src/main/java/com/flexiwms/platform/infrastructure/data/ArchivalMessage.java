package com.flexiwms.platform.infrastructure.data;

import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.introspect.Annotated;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.fasterxml.jackson.databind.jsontype.TypeSerializer;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArchivalMessage extends ObjectPoolItemBookKeeping implements ObjectPool.ObjectPoolItem<ArchivalMessage> {

    private String podName;
    private String nameSpace;
    private String handlerName;
    private Message inboundPayload;
    private Object handledObject;
    private List<Message> outboundPayloads;
    private long e2eTime;
    private List<Long> decodeTimes;
    private List<Long> handleTimes;
    private List<Long> interpretTimes;
    private Map<String, List<Long>> writeTimes;
    private List<Throwable> singleStageExceptions;
    private List<Throwable> decodeExceptions;
    private List<Throwable> handleExceptions;
    private List<Throwable> interpretExceptions;
    private Map<String, List<Throwable>> writeExceptions;
    private String sourceResource;
    private List<String> sinkResource;
    private String projectionSink;

    @JsonIgnore
    private static final ObjectMapper objectMapper;

    @JsonIgnore
    private transient ObjectPool.Disposer<ArchivalMessage> disposer;

    private static class IgnoreEmptyBeanIntrospector extends JacksonAnnotationIntrospector {
        @Override
        public JsonInclude.Value findPropertyInclusion(Annotated a) {
            JsonInclude.Value existingValue = super.findPropertyInclusion(a);
            if(existingValue == null || existingValue.getValueInclusion() == JsonInclude.Include.USE_DEFAULTS && a.getRawType().getDeclaredFields().length == 0) {
                return JsonInclude.Value.construct(JsonInclude.Include.NON_EMPTY, JsonInclude.Include.ALWAYS);
            }
            return existingValue;
        }
    }

    private static class ThrowableSerializer extends JsonSerializer<Throwable> {
        @Override
        public void serialize(Throwable throwable, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws java.io.IOException {
            jsonGenerator.writeStartObject();
            jsonGenerator.writeObjectField("class", throwable.getClass().getName());
            jsonGenerator.writeObjectField("message", throwable.getMessage());
            jsonGenerator.writeObjectField("stackTrace", JsonHelper.getInstance().truncateBySize(throwable.getStackTrace(),1024));
            jsonGenerator.writeEndObject();
        }

        @Override
        public void serializeWithType(Throwable throwable, JsonGenerator jsonGenerator, SerializerProvider serializerProvider, TypeSerializer typeSerializer) throws IOException {
            serialize(throwable, jsonGenerator, serializerProvider);
        }
    }

    private static class MessageSerializer extends JsonSerializer<Message> {
        @Override
        public void serialize(Message value, JsonGenerator jsonGenerator, SerializerProvider provider) throws IOException {
            jsonGenerator.writeStartObject();
            jsonGenerator.writeObjectField("metadata", value.getMetadata());
            jsonGenerator.writeObjectField("traceInfo", value.getTraceInfo());
            jsonGenerator.writeObjectField("operationInfo", value.getOperationInfo());
            jsonGenerator.writeStringField("id", value.getId());
            jsonGenerator.writeStringField("name", value.getName());
            jsonGenerator.writeStringField("data", new String(value.getData()));
            jsonGenerator.writeObjectField("resourceProperties", value.getResourceProperties());
            jsonGenerator.writeStringField("timestamp", value.getTimestamp().toString());

            value.getPartitionId().ifPresent(x -> {
                try {
                    jsonGenerator.writeStringField("partitionId", x);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            jsonGenerator.writeEndObject();
        }
    }

    static {
        objectMapper = new ObjectMapper()
                .setSerializationInclusion(JsonInclude.Include.NON_NULL)
                .setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY)
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .setAnnotationIntrospector(new IgnoreEmptyBeanIntrospector())
                .registerModule(new SimpleModule().addSerializer(Throwable.class, new ThrowableSerializer()).addSerializer(Message.class, new MessageSerializer()));

    }

    public ArchivalMessage() {

    }

    public long getInboundMessageCreationTimeInMs() {
        return this.inboundPayload.getTimestamp().toInstant().toEpochMilli();
    }

    public ArchivalMessage setPodName(String podName) {
        this.podName = podName;
        return this;
    }
    public ArchivalMessage setNameSpace(String nameSpace) {
        this.nameSpace = nameSpace;
        return this;
    }
    public ArchivalMessage setHandlerName(String handlerName) {
        this.handlerName = handlerName;
        return this;
    }
    public ArchivalMessage setInboundPayload(Message inboundPayload) {
        this.inboundPayload = inboundPayload;
        return this;
    }
    public ArchivalMessage setHandledObject(Object handledObject) {
        try {
            this.handledObject = objectMapper.readValue(JsonHelper.getInstance().serializeToBytes(handledObject), new TypeReference<>() {});
        } catch (IOException e) {
            this.handledObject = handledObject;
        }
        return this;
    }
    public ArchivalMessage setOutboundPayload(Message outboundPayload) {
        if(this.outboundPayloads == null) {
            this.outboundPayloads = new ArrayList<>();
        }
        this.outboundPayloads.add(outboundPayload);
        return this;
    }
    public ArchivalMessage setE2eTime(long e2eTime) {
        this.e2eTime = e2eTime;
        return this;
    }
    public ArchivalMessage setDecodeTimes(Long decodeTimes) {
        if(this.decodeTimes == null) {
            this.decodeTimes = new ArrayList<>();
        }
        this.decodeTimes.add(decodeTimes);
        return this;
    }
    public ArchivalMessage setHandleTimes(Long handleTime) {
        if(this.handleTimes == null) {
            this.handleTimes = new ArrayList<>();
        }
        this.handleTimes.add(handleTime);
        return this;
    }
    public ArchivalMessage setInterpretTimes(Long interpretTime) {
        if(this.interpretTimes == null) {
            this.interpretTimes = new ArrayList<>();
        }
        this.interpretTimes.add(interpretTime);
        return this;
    }
    public ArchivalMessage setWriteTime(String messageId, long writeTime) {
        if(this.writeTimes == null) {
            this.writeTimes = new HashMap<>();
        }
        this.writeTimes.computeIfAbsent(messageId, k -> new ArrayList<>()).add(writeTime);
        return this;
    }

    public ArchivalMessage setSingleStageException(Throwable singleStageException) {
        if(this.singleStageExceptions == null) {
            this.singleStageExceptions = new ArrayList<>();
        }
        this.singleStageExceptions.add(singleStageException);
        return this;
    }
    public ArchivalMessage setDecodeException(Throwable decodeException) {
        if(decodeException == null) {
            return this;
        }
        if(this.decodeExceptions == null) {
            this.decodeExceptions = new ArrayList<>();
        }
        this.decodeExceptions.add(decodeException);
        return this;
    }

    public ArchivalMessage setHandleException(Throwable handleException) {
        if(handleException == null) {
            return this;
        }
        if(this.handleExceptions == null) {
            this.handleExceptions = new ArrayList<>();
        }
        this.handleExceptions.add(handleException);
        return this;
    }
    public ArchivalMessage setInterpretException(Throwable interpretException) {
        if (interpretException == null) {
            return this;
        }
        if (this.interpretExceptions == null) {
            this.interpretExceptions = new ArrayList<>();
        }
        this.interpretExceptions.add(interpretException);
        return this;
    }
    public ArchivalMessage setWriteException(String messageId, Throwable writeException) {
        if (writeException == null) {
            return this;
        }
        if (this.writeExceptions == null) {
            this.writeExceptions = new HashMap<>();
        }
        this.writeExceptions.computeIfAbsent(messageId, k -> new ArrayList<>()).add(writeException);
        return this;
    }
    public ArchivalMessage setSourceResource(String sourceResource) {
        this.sourceResource = sourceResource;
        return this;
    }
    public ArchivalMessage setSinkResource(String sinkResource) {
        if(this.sinkResource == null) {
            this.sinkResource = new ArrayList<>();
        }
        this.sinkResource.add(sinkResource);
        return this;
    }
    public ArchivalMessage setProjectionSink(String projectionSink) {
        this.projectionSink = projectionSink;
        return this;
    }
    public ArchivalMessage disposeInboundPayload() {
        if(inboundPayload !=null) {
            inboundPayload.dispose();
        }
        return this;
    }
    public ArchivalMessage disposeOutboundPayloads() {
        if(outboundPayloads != null) {
            outboundPayloads.forEach(Message::dispose);
        }
        return this;
    }

    public String toJson() throws JsonProcessingException {
        try {
            return objectMapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String toString() {
        try {
            return this.toJson();
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public ArchivalMessage initialize(ObjectPool.Disposer<ArchivalMessage> disposer) {
        this.disposer = disposer;
        return this;
    }

    public void dispose() {
        if(disposer != null) {
            disposer.dispose(this);
        }
    }

    @Override
    public ArchivalMessage reset() {
        this.podName = "";
        this.nameSpace = "";
        this.handlerName = "";
        this.inboundPayload = null;
        this.handledObject = null;
        this.outboundPayloads = null;
        this.e2eTime = 0;
        this.decodeTimes = null;
        this.handleTimes = null;
        this.interpretTimes = null;
        this.writeTimes = null;
        this.singleStageExceptions = null;
        this.decodeExceptions = null;
        this.handleExceptions = null;
        this.interpretExceptions = null;
        this.writeExceptions = null;
        this.sourceResource = "";
        this.sinkResource = null;
        this.projectionSink = "";
        return this;
    }

}
