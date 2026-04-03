package com.flexiwms.sifter.util;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

/**
 * This class represents a pair of a message and its sink.
 */
public class MessageToSinkData {

    private Message message;
    private ResourceDefinition messageSink;

    public MessageToSinkData() {
    }

    public MessageToSinkData(Message message, ResourceDefinition messageSink) {
        this.message = message;
        this.messageSink = messageSink;
    }

    public Message getMessage() {
        return message;
    }

    public void setMessage(Message message) {
        this.message = message;
    }

    public ResourceDefinition getMessageSink() {
        return messageSink;
    }
}
