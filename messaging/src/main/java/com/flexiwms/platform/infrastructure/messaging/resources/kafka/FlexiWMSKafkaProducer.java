package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.Serializer;

import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Future;

public class FlexiWMSKafkaProducer<K, V> extends KafkaProducer<K, V> {

    public FlexiWMSKafkaProducer(Map<String, Object> configs) {
        super(configs);
    }

    public FlexiWMSKafkaProducer(Map<String, Object> configs,
                                 Serializer<K> keySerializer,
                                 Serializer<V> valueSerializer) {
        super(configs, keySerializer, valueSerializer);
    }

    public FlexiWMSKafkaProducer(Properties properties) {
        super(properties);
    }

    public FlexiWMSKafkaProducer(Properties properties,
                                 Serializer<K> keySerializer,
                                 Serializer<V> valueSerializer) {
        super(properties, keySerializer, valueSerializer);
    }

    public Future<RecordMetadata> send(ProducerKafkaRecord<K, V> sendRecord) {
        return super.send(sendRecord);
    }

    public Future<RecordMetadata> send(ProducerKafkaRecord<K, V> sendRecord,
                                       Callback callback) {
        return super.send(sendRecord, callback);
    }
}
