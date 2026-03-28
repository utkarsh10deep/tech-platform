package com.flexiwms.platform.infrastructure.messaging.resources.kafka;


import com.flexiwms.platform.infrastructure.resources.TraceableMessage;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.commons.lang3.NotImplementedException;

import java.util.HashMap;
import java.util.Map;

public class ConsumerKafkaRecord implements TraceableMessage {

    private final ConsumerRecord<byte[], byte[]> consumerRecord;

    public ConsumerKafkaRecord(ConsumerRecord<byte[], byte[]> consumerRecord) {
        this.consumerRecord = consumerRecord;
    }

    public ConsumerRecord<byte[], byte[]> getRecord() {
        return consumerRecord;
    }

    @Override
    public void setHeader(final String key, final Object value) {
        throw new NotImplementedException("setHeader is not supported");
    }

    @Override
    public Map<String, Object> getHeaders() {
        final var headers = new HashMap<String, Object>();
        consumerRecord.headers().forEach(header ->
                headers.put(header.key(), ofNullable(header.value()))
        );
        return headers;
    }
}
