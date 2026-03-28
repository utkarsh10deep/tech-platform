package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import com.flexiwms.platform.infrastructure.data.ResourceProperties;

final class KafkaProperties implements ResourceProperties {

    private String topic;
    private int partition;
    private long offset;

    KafkaProperties() {
    }

    KafkaProperties(String topic, int partition, Long offset) {
        this.topic = topic;
        this.partition = partition;
        this.offset = offset;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public int getPartition() {
        return partition;
    }

    public void setPartition(int partition) {
        this.partition = partition;
    }

    public long getOffset() {
        return offset;
    }

    public void setOffset(long offset) {
        this.offset = offset;
    }
}
