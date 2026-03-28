package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import static com.google.common.base.Preconditions.checkArgument;

public final class KafkaDefinition extends ConsumableResourceDefinition {

    static {
        ResourceRegistry.registerOperation(KafkaDefinition.class, KafkaOperations::new);
    }

    private static final String TOPIC_REFERENCE = "-topicName-";
    private static final String CONSUMER_GROUP_REFERENCE = "-consumerGroupName-";

    private final String broker;
    private final String topic;
    private final Map<String, String> properties;
    private final String identifier;
    private final String resolvedHost;
    private int pollDelay;
    private String consumerGroup;
    private boolean useStreams;
    private long rewindOffsetByMinutes;

    private KafkaDefinition(final String broker,
                            final String topic,
                            final Map<String, String> properties,
                            final boolean consumeAsync,
                            final boolean isArchivalEnabled,
                            final String archivalSink) {
        super(consumeAsync, isArchivalEnabled, archivalSink);

        KafkaDefinitionValidator.checkBrokerAndTopic(broker, topic);

        this.broker = broker;
        this.topic = topic;
        this.properties = properties;
        this.identifier = String.format("kafka://%s/%s", broker, topic);
        this.resolvedHost = Settings.getInstance().getHostLookup(broker);

        KafkaDefinitionValidator.checkResolvedHost(resolvedHost);
    }

    private static class KafkaDefinitionValidator {

        private static final String WHITESPACE_SEPARATED_REGEX = ".*[,\\\\\\s]\\s+[^,\\\\\\s].*";
        private static final Pattern ILLEGAL_HOST_WHITESPACE_SEPARATED_PATTERN =
                Pattern.compile(WHITESPACE_SEPARATED_REGEX);

        private static void checkResolvedHost(String resolvedHost) {
            checkArgument(!resolvedHost.contains(";"), "broker (list) must not contain semicolon.");
            if (ILLEGAL_HOST_WHITESPACE_SEPARATED_PATTERN.matcher(resolvedHost).matches()) {
                throw new IllegalArgumentException("broker (list) must not contain phrases separated by whitespace.");
            }
        }

        private static void checkBrokerAndTopic(String broker, String topic) {
            checkArgument(!Strings.isNullOrEmpty(broker), "broker value is mandatory");
            checkArgument(!Strings.isNullOrEmpty(topic), "topic value is mandatory");
        }
    }

    protected static ResourceDefinition parse(final String uriString) throws URISyntaxException {
        final var uri = new URI(uriString);
        final var parameters = ResourceUtil.extractParameters(uriString);
        final var broker = uri.getAuthority();
        final var topic = uri.getPath().replace("/", "");
        final var consumerGroup = parameters.remove("consumergroup");
        final var consumeAsync = Optional.ofNullable(parameters.remove("consumeasync"))
                .map(Boolean::parseBoolean)
                .orElse(true);
        final var isArchivalEnabled = Optional.ofNullable(parameters.remove("archivemessage"))
                .map(Boolean::parseBoolean)
                .orElse(false);
        final var archivalSink = Optional.ofNullable(parameters.remove("archivalsink"))
                .orElse(null);
        final var pollDelay = Optional.ofNullable(parameters.remove("polldelay"))
                .map(Integer::parseInt)
                .orElse(500);
        final var useStreams = Optional.ofNullable(parameters.remove("usestreams"))
                .map(Boolean::parseBoolean)
                .orElse(false);
        final var checkpointBehavior = Optional.ofNullable(parameters.remove("checkpointbehavior"))
                .map(String::toUpperCase)
                .map(CheckpointBehavior::valueOf)
                .orElse(CheckpointBehavior.AUTO);
        final var checkpointFrequency = Optional.ofNullable(parameters.remove("checkpointfrequency"))
                .map(Integer::parseInt)
                .orElse(1000);
        final var rewindOffsetByMinutes = Optional.ofNullable(parameters.remove("rewindoffsetbyminutes"))
                .map(Long::parseLong)
                .orElse(0L);
        final var selector = Optional.ofNullable(parameters.remove("selector"))
                .orElse(null);
        final var staticHeaders = extractStaticHeadersFromUri(parameters);

        final var kafkaDefinition = new KafkaDefinition(
                broker, topic, parameters, consumeAsync, isArchivalEnabled, archivalSink);

        kafkaDefinition.consumerGroup = consumerGroup;
        kafkaDefinition.pollDelay = pollDelay;
        kafkaDefinition.useStreams = useStreams;
        kafkaDefinition.rewindOffsetByMinutes = rewindOffsetByMinutes;
        kafkaDefinition.setCheckpointBehavior(checkpointBehavior);
        kafkaDefinition.setCheckpointFrequency(checkpointFrequency);
        kafkaDefinition.setSelector(selector);
        kafkaDefinition.substituteParameters();
        kafkaDefinition.setStaticHeaders(staticHeaders);

        if (useStreams && rewindOffsetByMinutes > 0) {
            throw new IllegalArgumentException("Rewinding of offsets cannot be used with the streams api");
        }

        return kafkaDefinition;
    }

    String getResolvedHost() {
        return resolvedHost;
    }

    String getBroker() {
        return broker;
    }

    String getTopic() {
        return topic;
    }

    String getConsumerGroup() {
        return consumerGroup;
    }

    int getPollDelay() {
        return pollDelay;
    }

    boolean useStreams() {
        return useStreams;
    }

    long getRewindOffsetByMinutes() {
        return rewindOffsetByMinutes;
    }

    Map<String, String> getProperties() {
        return properties;
    }

    private void substituteParameters() {
        properties.entrySet().forEach(entry ->
                Optional.ofNullable(entry.getValue())
                        .map(v -> v.contains(TOPIC_REFERENCE) ? v.replace(TOPIC_REFERENCE, topic) : v)
                        .map(v -> v.contains(CONSUMER_GROUP_REFERENCE)
                                ? v.replace(CONSUMER_GROUP_REFERENCE, consumerGroup)
                                : v)
                        .ifPresent(entry::setValue));
    }

    @Override
    public String getIdentifier() {
        return identifier;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.of(String.format("kafka://%s/%s", resolvedHost, topic));
    }

    @Override
    public String getScheme() {
        return "kafka";
    }

    @Override
    public String getUri() {
        try {
            final var host = String.format("%s/%s", getBroker(), getTopic());
            return ResourceUtil.buildUri(getScheme(), host, getProperties()).toString();
        } catch (final URISyntaxException ex) {
            return "";
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        KafkaDefinition that = (KafkaDefinition) o;
        return pollDelay == that.pollDelay
                && useStreams == that.useStreams
                && rewindOffsetByMinutes == that.rewindOffsetByMinutes
                && Objects.equals(broker, that.broker)
                && Objects.equals(topic, that.topic)
                && Objects.equals(properties, that.properties)
                && Objects.equals(identifier, that.identifier)
                && Objects.equals(resolvedHost, that.resolvedHost)
                && Objects.equals(consumerGroup, that.consumerGroup);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                super.hashCode(),
                broker,
                topic,
                properties,
                identifier,
                resolvedHost,
                pollDelay,
                consumerGroup,
                useStreams,
                rewindOffsetByMinutes);
    }
}
