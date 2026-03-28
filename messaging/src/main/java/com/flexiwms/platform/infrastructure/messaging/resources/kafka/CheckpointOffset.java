package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import org.apache.kafka.clients.consumer.OffsetAndMetadata;

public class CheckpointOffset extends OffsetAndMetadata {

    private boolean completed;

    public CheckpointOffset(final long offset) {
        super(offset);
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(final boolean completed) {
        this.completed = completed;
    }
}
