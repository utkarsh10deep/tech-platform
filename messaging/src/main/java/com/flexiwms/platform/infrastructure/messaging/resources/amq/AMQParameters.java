package com.flexiwms.platform.infrastructure.messaging.resources.amq;

import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;

import java.util.Map;

public class AMQParameters {

    private boolean consumeAsync;
    private boolean isArchivalEnabled;
    private int pollDelay;
    private int deliveryDelay;
    private CheckpointBehavior checkpointBehavior;
    private int checkpointFrequency;
    private String authId;
    private String selector;
    private String messageType;
    private String archivalSink;
    private Map<String, String> headers;

    public boolean isConsumeAsync() {
        return consumeAsync;
    }

    public AMQParameters setConsumeAsync(boolean consumeAsync) {
        this.consumeAsync = consumeAsync;
        return this;
    }

    public boolean isArchivalEnabled() {
        return isArchivalEnabled;
    }

    public AMQParameters setIsArchivalEnabled(boolean isArchivalEnabled) {
        this.isArchivalEnabled = isArchivalEnabled;
        return this;
    }

    public int getPollDelay() {
        return pollDelay;
    }

    public AMQParameters setPollDelay(int pollDelay) {
        this.pollDelay = pollDelay;
        return this;
    }

    public int getDeliveryDelay() {
        return deliveryDelay;
    }

    public AMQParameters setDeliveryDelay(int deliveryDelay) {
        this.deliveryDelay = deliveryDelay;
        return this;
    }

    public CheckpointBehavior getCheckpointBehavior() {
        return checkpointBehavior;
    }

    public AMQParameters setCheckpointBehavior(CheckpointBehavior checkpointBehavior) {
        this.checkpointBehavior = checkpointBehavior;
        return this;
    }

    public int getCheckpointFrequency() {
        return checkpointFrequency;
    }

    public AMQParameters setCheckpointFrequency(int checkpointFrequency) {
        this.checkpointFrequency = checkpointFrequency;
        return this;
    }

    public String getAuthId() {
        return authId;
    }

    public AMQParameters setAuthId(String authId) {
        this.authId = authId;
        return this;
    }

    public String getSelector() {
        return selector;
    }

    public AMQParameters setSelector(String selector) {
        this.selector = selector;
        return this;
    }

    public String getMessageType() {
        return messageType;
    }

    public AMQParameters setMessageType(String messageType) {
        this.messageType = messageType;
        return this;
    }

    public String getArchivalSink() {
        return archivalSink;
    }

    public AMQParameters setArchivalSink(String archivalSink) {
        this.archivalSink = archivalSink;
        return this;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public AMQParameters setHeaders(Map<String, String> headers) {
        this.headers = headers;
        return this;
    }
}
