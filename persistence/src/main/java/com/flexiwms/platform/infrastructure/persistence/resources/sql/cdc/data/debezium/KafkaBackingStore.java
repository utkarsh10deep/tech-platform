package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import java.util.Properties;

public record KafkaBackingStore(
        String topic,
        String bootstrapServers,
        String securityProtocol,
        String truststoreLocation,
        String truststorePassword,
        String keystoreLocation,
        String keystorePassword,
        String keyPassword,
        String appIdentifier,
        String partition,
        String replicationFactor
) {

    private static final String SCHEMA_SUFFIX = ".schema";
    private static final String OFFSET_SUFFIX = ".offset";

    public Properties getKafkaBackingStoreProperties() {
        Properties properties = new Properties();

        properties.setProperty("offset.storage", "org.apache.kafka.connect.storage.KafkaOffsetBackingStore");
        properties.setProperty("schema.history.internal", "io.debezium.storage.kafka.history.KafkaSchemaHistory");

        properties.setProperty("schema.history.internal.kafka.topic", topic + SCHEMA_SUFFIX);
        properties.setProperty("schema.history.internal.kafka.bootstrap.servers", bootstrapServers);

        properties.setProperty("schema.history.internal.producer.security.protocol", securityProtocol);
        properties.setProperty("schema.history.internal.producer.ssl.truststore.location", truststoreLocation);
        properties.setProperty("schema.history.internal.producer.ssl.truststore.password", truststorePassword);
        properties.setProperty("schema.history.internal.producer.ssl.keystore.location", keystoreLocation);
        properties.setProperty("schema.history.internal.producer.ssl.keystore.password", keystorePassword);
        properties.setProperty("schema.history.internal.producer.ssl.key.password", keyPassword);

        properties.setProperty("schema.history.internal.consumer.security.protocol", securityProtocol);
        properties.setProperty("schema.history.internal.consumer.ssl.truststore.location", truststoreLocation);
        properties.setProperty("schema.history.internal.consumer.ssl.truststore.password", truststorePassword);
        properties.setProperty("schema.history.internal.consumer.ssl.keystore.location", keystoreLocation);
        properties.setProperty("schema.history.internal.consumer.ssl.keystore.password", keystorePassword);
        properties.setProperty("schema.history.internal.consumer.ssl.key.password", keyPassword);

        properties.setProperty("offset.storage.topic", topic + OFFSET_SUFFIX);
        properties.setProperty("bootstrap.servers", bootstrapServers);
        properties.setProperty("security.protocol", securityProtocol);
        properties.setProperty("ssl.truststore.location", truststoreLocation);
        properties.setProperty("ssl.truststore.password", truststorePassword);
        properties.setProperty("ssl.keystore.location", keystoreLocation);
        properties.setProperty("ssl.keystore.password", keystorePassword);
        properties.setProperty("ssl.key.password", keyPassword);
        properties.setProperty("app.identifier", appIdentifier);
        properties.setProperty("offset.storage.partitions", partition);
        properties.setProperty("offset.storage.replication.factor", replicationFactor);

        return properties;
    }
}
