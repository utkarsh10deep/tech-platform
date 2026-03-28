package com.flexiwms.platform.infrastructure.messaging.resources.kafka;


import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import org.apache.kafka.clients.producer.RecordMetadata;

import java.util.HashMap;
import java.util.Map;

final class KafkaWriteResult implements WriteResult {

    private final Map<String, Object> metadata;

    KafkaWriteResult(RecordMetadata result) {
        metadata = new HashMap<>();
        metadata.put("topic", result.topic());
        metadata.put("partition", result.partition());
        metadata.put("offset", result.offset());
    }

    @Override
    public byte[] getData() {
        return new byte[0];
    }

    @Override
    public Map<String, Object> getMetadata() {
        return metadata;
    }
}
