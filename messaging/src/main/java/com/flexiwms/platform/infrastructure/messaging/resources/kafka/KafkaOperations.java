package com.flexiwms.platform.infrastructure.messaging.resources.kafka;


import com.google.common.hash.Hashing;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.certificate.CertValidator;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.data.ResourceProperties;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.exceptions.TransientException;
import com.flexiwms.platform.infrastructure.function.Action;
import com.flexiwms.platform.infrastructure.operation.*;
import com.flexiwms.platform.infrastructure.operation.consume.*;
import com.flexiwms.platform.infrastructure.operation.read.*;
import com.flexiwms.platform.infrastructure.operation.write.*;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.utils.*;

import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.clients.producer.internals.DefaultPartitioner;
import org.apache.kafka.common.*;
import org.apache.kafka.common.errors.*;
import org.apache.kafka.common.record.CompressionType;
import org.apache.kafka.common.serialization.*;
import org.apache.commons.lang3.StringUtils;

import org.apache.logging.log4j.*;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.Function;

import static com.google.common.base.Preconditions.checkNotNull;

final class KafkaOperations implements ResourceOperations {

    private static final Logger log = LogManager.getLogger(KafkaOperations.class);

    private static final ConcurrentHashMap<KafkaDefinition, FlexiWMSKafkaProducer<byte[], byte[]>> producerCache = new ConcurrentHashMap<>();

    private static final int CONSUMER_READY_CHECK_INTERVAL = 1000;
    private static final int CONSUMER_READY_CHECK_COUNT = 15;
    private static final int COORDINATOR_BUFFER_SIZE = 1024;

    private static final String ACKS_CONFIG = "all";

    private static final String TRUSTSTORE_LOCATION = "ssl.truststore.location";
    private static final String TRUSTSTORE_PASSWORD = "ssl.truststore.password";
    private static final String KEYSTORE_LOCATION = "ssl.keystore.location";
    private static final String KEYSTORE_PASSWORD = "ssl.keystore.password";

    private static final String KEYSTORE = "keystore";
    private static final String TRUSTSTORE = "truststore";

    private static FlexiWMSKafkaProducer<byte[], byte[]> getProducer(final KafkaDefinition kafkaDefinition) {
        return producerCache.computeIfAbsent(kafkaDefinition, definition -> {

            log.debug("Creating new producer for cluster={}", definition.getResolvedHost());

            final Properties properties = new Properties();
            properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, definition.getResolvedHost());
            properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class.getName());
            properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class.getName());
            properties.put(ProducerConfig.PARTITIONER_CLASS_CONFIG, MessagePartitioner.class.getName());
            properties.put(ProducerConfig.BATCH_SIZE_CONFIG, 1);
            properties.put(ProducerConfig.ACKS_CONFIG, ACKS_CONFIG);
            properties.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, CompressionType.LZ4.name);

            addToProperties(properties, kafkaDefinition);
            registerCertificatesForValidation(kafkaDefinition.getIdentifier(), properties);

            return new FlexiWMSKafkaProducer<>(properties);
        });
    }

    private static void addToProperties(Properties properties, KafkaDefinition kafkaDefinition) {
        for (var entry : kafkaDefinition.getProperties().entrySet()) {
            properties.put(entry.getKey(), entry.getValue());
        }
    }

    private static boolean isTransientException(Exception ex) {
        return (ex instanceof RetriableException) || (ex instanceof InterruptException);
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition resourceDefinition,
                                                final Message message) {

        final var result = new CompletableFuture<WriteResult>();

        try {
            final var kafkaDefinition = (KafkaDefinition) resourceDefinition;
            final var key = message.getPartitionId().map(id -> id.getBytes()).orElse(null);

            final var record = new ProducerRecord<>(
                    kafkaDefinition.getTopic(),
                    key,
                    message.getData()
            );

            final var producer = getProducer(kafkaDefinition);

            producer.send(record, (metadata, ex) -> {
                if (ex == null) {
                    result.complete(new KafkaWriteResult(metadata));
                } else if (isTransientException(ex)) {
                    result.completeExceptionally(new TransientException(ex));
                } else {
                    result.completeExceptionally(new NonTransientException(ex));
                }
            });

        } catch (Exception ex) {
            result.completeExceptionally(new NonTransientException(ex));
        }

        return result;
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo,
                                                        ResourceDefinition definition,
                                                        List<Message> messages) {

        List<WriteManyResultItem> failed = Collections.synchronizedList(new ArrayList<>());
        List<WriteManyResultItem> success = Collections.synchronizedList(new ArrayList<>());

        return CompletableFuture.allOf(
                messages.stream()
                        .map(msg -> write(writeInfo, definition, msg)
                                .whenComplete((res, ex) -> {
                                    if (ex == null) {
                                        success.add(new WriteManyResultItem(res, null));
                                    } else {
                                        failed.add(new WriteManyResultItem(res, (Exception) ex));
                                    }
                                }))
                        .toArray(CompletableFuture[]::new)
        ).thenApply(v -> new WriteManyResult(failed, success));
    }

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition resourceDefinition) {
        throw new NonTransientException(new UnsupportedOperationException("Kafka read is not supported"));
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition resourceDefinition) {
        throw new NonTransientException(new UnsupportedOperationException("Kafka readMany is not supported"));
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation consumeInfo,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {
        return consumeWithConsumer(consumeInfo, (KafkaDefinition) resourceDefinition, consumer);
    }

    // ===================== CONSUMER =====================

    private static void subscribe(
            final KafkaDefinition kafkaDefinition,
            final org.apache.kafka.clients.consumer.Consumer<byte[], byte[]> kafkaConsumer,
            final String consumerGroup,
            final KafkaCheckpointHelper checkpointHelper,
            final AtomicReference<ConsumerState> state,
            final Duration pollDuration) {
        kafkaConsumer.subscribe(Collections.singletonList(kafkaDefinition.getTopic()));
        kafkaConsumer.poll(pollDuration);
        state.set(ConsumerState.READY);
    }

    private ConsumeToken consumeWithConsumer(final ConsumeInformation information,
                                             final KafkaDefinition kafkaDefinition,
                                             final Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final var pollDuration = Duration.ofMillis(kafkaDefinition.getPollDelay());
        final var isCancelled = new AtomicBoolean(false);

        final Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaDefinition.getResolvedHost());

        final var consumerGroup = kafkaDefinition.getConsumerGroup();
        checkNotNull(consumerGroup, "consumerGroup value is mandatory");

        properties.put(ConsumerConfig.GROUP_ID_CONFIG, consumerGroup);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class.getName());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class.getName());
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

        addToProperties(properties, kafkaDefinition);
        registerCertificatesForValidation(kafkaDefinition.getIdentifier(), properties);

        final org.apache.kafka.clients.consumer.Consumer<byte[], byte[]> kafkaConsumer =
                new KafkaConsumer<>(properties);

        final var thread = new Thread(() -> {
            subscribe(kafkaDefinition, kafkaConsumer, consumerGroup, new KafkaCheckpointHelper(kafkaDefinition.getTopic(), kafkaConsumer), new AtomicReference<>(ConsumerState.CONNECTING), pollDuration);

            while (!isCancelled.get()) {
                try {
                    var records = kafkaConsumer.poll(pollDuration);
                    for (var record : records) {
                        Message message = MessagePool.getInstance().get()
                                .setData(record.value());

                        consumer.apply(message);
                    }
                } catch (Exception ex) {
                    if (!isTransientException(ex)) {
                        break;
                    }
                }
            }

            kafkaConsumer.close();
        });

        thread.start();

        return new ConsumeToken(Action.NOTHING, () -> isCancelled.set(true));
    }

    // ===================== PARTITIONER =====================

    public static final class MessagePartitioner extends DefaultPartitioner {

        private static final ConcurrentHashMap<ClusterTopicKey, List<PartitionInfo>> partitionInfos = new ConcurrentHashMap<>();

        private static List<PartitionInfo> getPartitionInfo(Cluster cluster, String topic) {
            ClusterTopicKey key = new ClusterTopicKey(cluster.clusterResource().clusterId(), topic);
            return partitionInfos.computeIfAbsent(key, k -> cluster.availablePartitionsForTopic(topic));
        }

        @Override
        public int partition(String topic,
                             Object key,
                             byte[] keyBytes,
                             Object value,
                             byte[] valueBytes,
                             Cluster cluster) {

            if (keyBytes == null) {
                return super.partition(topic, key, keyBytes, value, valueBytes, cluster);
            }

            int partitions = getPartitionInfo(cluster, topic).size();
            int partition = Hashing.sha512().hashBytes(keyBytes).asInt() % partitions;

            return Math.abs(partition);
        }

        private static class ClusterTopicKey {
            private final String identifier;

            ClusterTopicKey(String clusterId, String topic) {
                this.identifier = clusterId + "/" + topic;
            }

            @Override
            public boolean equals(Object o) {
                if (this == o) return true;
                if (!(o instanceof ClusterTopicKey)) return false;
                return Objects.equals(identifier, ((ClusterTopicKey) o).identifier);
            }

            @Override
            public int hashCode() {
                return identifier.hashCode();
            }
        }
    }

    // ===================== STATE =====================

    private enum ConsumerState {
        CONNECTING,
        READY,
        FAILED,
        STATE_CHECK_ELAPSED
    }

    private static void registerCertificatesForValidation(String identifier, Properties properties) {
        registerCertificate(properties, TRUSTSTORE_LOCATION, TRUSTSTORE_PASSWORD, TRUSTSTORE, identifier);
        registerCertificate(properties, KEYSTORE_LOCATION, KEYSTORE_PASSWORD, KEYSTORE, identifier);
    }

    private static void registerCertificate(Properties properties,
                                            String locationKey,
                                            String passwordKey,
                                            String type,
                                            String identifier) {

        var location = properties.getProperty(locationKey);
        if (StringUtils.isNotBlank(location)) {
            CertValidator.getInstance().register(
                    identifier + "_" + type,
                    location,
                    properties.getProperty(passwordKey)
            );
        }
    }
}
