package com.flexiwms.platform.infrastructure.operation.consume;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.common.base.Throwables;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.DeadLetterWriter;

import java.util.Map;

public class ConsumeFailure {

    public static final String NO_REPLAY_DESTINATION_INDICATOR = "none";

    private String id;
    private String name;
    private String source;
    private String originalPayload;
    private Map<String, Object> originalMetadata;
    private String originalMessageTime;
    private String exception;

    @JsonProperty(defaultValue = NO_REPLAY_DESTINATION_INDICATOR)
    private String replayDestination;

    public String getName() {
        return name;
    }

    public ConsumeFailure() {
    }

    public ConsumeFailure(DeadLetterWriter.Context deadLetterContext) {
        this.name = deadLetterContext.name();
        this.source = deadLetterContext.source();
        this.replayDestination = deadLetterContext.replayDestination();
        this.exception = Throwables.getStackTraceAsString(deadLetterContext.error());
    }

    public ConsumeFailure setName(String name) {
        this.name = name;
        return this;
    }

    public String getSource() {
        return source;
    }

    public ConsumeFailure setSource(String source) {
        this.source = source;
        return this;
    }

    public String getOriginalPayload() {
        return originalPayload;
    }

    public ConsumeFailure setOriginalPayload(String originalPayload) {
        this.originalPayload = originalPayload;
        return this;
    }

    public Map<String, Object> getOriginalMetadata() {
        return originalMetadata;
    }

    public ConsumeFailure setOriginalMetadata(Map<String, Object> originalMetadata) {
        this.originalMetadata = originalMetadata;
        return this;
    }

    public String getOriginalMessageTime() {
        return originalMessageTime;
    }

    public ConsumeFailure setOriginalMessageTime(String originalMessageTime) {
        this.originalMessageTime = originalMessageTime;
        return this;
    }

    public String getException() {
        return exception;
    }

    public ConsumeFailure setException(String exception) {
        this.exception = exception;
        return this;
    }

    public ConsumeFailure setException(Throwable exception) {
        this.exception = Throwables.getStackTraceAsString(exception);
        return this;
    }

    public ConsumeFailure setOriginalMessageFields(Message message) {
        this.id = message.getId();
        this.originalMetadata = message.getMetadata();
        this.originalMessageTime = message.getTimestamp().toString();
        this.originalPayload = new String(message.getData());
        return this;
    }

    public String getId() {
        return id;
    }

    public ConsumeFailure setId(String id) {
        this.id = id;
        return this;
    }

    public void setReplayDestination(String replayDestination) {
        this.replayDestination = replayDestination;
    }

    public String getReplayDestination() {
        return replayDestination;
    }
}
