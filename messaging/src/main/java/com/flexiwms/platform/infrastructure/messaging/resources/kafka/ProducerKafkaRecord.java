package com.flexiwms.platform.infrastructure.messaging.resources.kafka;


import com.flexiwms.platform.infrastructure.resources.TraceableMessage;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;

import java.util.HashMap;
import java.util.Map;

public class ProducerKafkaRecord<K, V> extends ProducerRecord<K, V> implements TraceableMessage {

    ProducerKafkaRecord(String topic, K key, V value) {
        super(topic, key, value);
    }

    @Override
    public void setHeader(final String key,
                          final Object value) {
        headers().add(key, ofNullable(value));
    }

    @Override
    public Map<String, Object> getHeaders() {
        final var headers = new HashMap<String, Object>();
        headers().forEach((Header header) -> headers.put(header.key(), ofNullable(header.value())));
        return headers;
    }
}
