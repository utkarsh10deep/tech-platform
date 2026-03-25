package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.p2p;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.IBMMQDefinition;
import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import com.ibm.msg.client.wmq.common.CommonConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;

import static com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.p2p.IBMMQP2PResource.IBMMQ_P2P_SCHEME;
import static com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.p2p.IBMMQP2PResource.URI_FORMAT;

public class IBMMQP2PDefinition extends IBMMQDefinition {

    private static final Logger log = LogManager.getLogger(IBMMQP2PDefinition.class);

    static {
        ResourceRegistry.registerOperation(IBMMQP2PDefinition.class, IBMMQP2POperations::new);
    }

    private final boolean isExclusive;
    private final String queue;
    private final Integer batchSize;
    private final String uri;

    public IBMMQP2PDefinition(final String queueManagerName,
                              final String hostName,
                              final String channel,
                              final String queueName,
                              final int batchSize,
                              final int pollDelay,
                              final int deliveryDelay,
                              final String authId,
                              final Map<String, String> mqHeaders,
                              final boolean consumeAsync,
                              final boolean isArchivalEnabled,
                              final String archivalSink,
                              final boolean isExclusive,
                              final String selector,
                              final String messageType,
                              final int retryTimeoutInSeconds) {

        super(
                IBMMQ_P2P_SCHEME,
                queueManagerName,
                hostName,
                channel,
                pollDelay,
                deliveryDelay,
                authId,
                mqHeaders,
                consumeAsync,
                isArchivalEnabled,
                archivalSink,
                selector,
                messageType,
                retryTimeoutInSeconds
        );

        if (isExclusive) {
            throw new IllegalArgumentException("Exclusive connection is not supported");
        }

        this.isExclusive = isExclusive;
        this.queue = queueName;
        this.batchSize = batchSize;
        this.uri = String.format("%s://%s/%s?queueManager=%s&channel=%s",
                IBMMQ_P2P_SCHEME,
                hostName,
                getDestinationName(),
                queueManagerName,
                channel);
    }

    protected static IBMMQP2PDefinition parse(final String uri) throws URISyntaxException {
        final var updatedUri = validateAndParse(uri);
        final var hostName = updatedUri.getAuthority();
        final var parameters = ResourceUtil.parse(uri);
        final var rawMqHeaders = parameters.getStringOrDefault("headers", "");
        final var batchSize = parameters.getIntegerOrDefault("batchSize", 1);
        final var consumeAsync = parameters.getBooleanOrDefault("consumeAsync", true);
        final var isArchivalEnabled = parameters.getBooleanOrDefault("archiveMessage", false);
        final var archivalSink = parameters.getStringOrDefault("archivalSink", null);
        final var pollDelay = parameters.getIntegerOrDefault("pollDelay", 500);
        final var deliveryDelay = parameters.getIntegerOrDefault("deliveryDelay", 0);
        final var checkpointBehavior = parameters.getString("checkpointBehavior")
                .map(String::toUpperCase)
                .map(CheckpointBehavior::valueOf)
                .orElse(CheckpointBehavior.AUTO);
        final var checkpointFrequency = parameters.getIntegerOrDefault("checkpointFrequency", 5000);
        final var authId = parameters.getStringOrDefault("authId", "");
        final var isExclusive = parameters.getBooleanOrDefault("isExclusive", false);
        final var selector = parameters.getStringOrDefault("selector", null);
        final var messageType = parameters.getStringOrDefault("messageType", "bytes").toLowerCase();
        final var mqHeaders = ResourceUtil.delimitedParameterToMap(";", ":", rawMqHeaders);
        final var scheme = updatedUri.getScheme();
        final var paths = updatedUri.getPath().split("/");
        final var retryTimeout = parameters.getIntegerOrDefault("retryTimeout",
                CommonConstants.WMQ_CLIENT_RECONNECT_TIMEOUT_DEFAULT);

        String queueManager = "";
        String queue = "";
        String channel = "";

        switch (paths.length) {
            case 4:
                queueManager = paths[1];
                queue = paths[2];
                channel = paths[3];
                break;
            case 2:
                queueManager = parameters.getStringOrDefault("queueManager", "");
                queue = paths[1];
                channel = parameters.getStringOrDefault("channel", "");
                break;
            default:
                throw new URISyntaxException(uri, "Malformed URI. Expected format=" + URI_FORMAT);
        }

        if (Strings.isNullOrEmpty(updatedUri.getHost())) {
            throw new URISyntaxException(uri, "Malformed URI. Host is missing");
        }

        if (Objects.isNull(queueManager) || Objects.isNull(channel) || Objects.isNull(queue)) {
            final var error = String.format(
                    "IBMMQ-P2P resource uri requires QueueManager, Channel and Queue uri=%s",
                    uri);
            log.error(error);
            throw new URISyntaxException(uri, error);
        } else if (!scheme.equals(IBMMQ_P2P_SCHEME)) {
            final var error = String.format("%s must be the scheme of the resource uri uri=%s",
                    IBMMQ_P2P_SCHEME,
                    uri);
            log.error(error);
            throw new URISyntaxException(uri, error);
        }

        final var staticHeaders = extractStaticHeadersFromUri(parameters);

        final var definition = new IBMMQP2PDefinition(
                queueManager,
                hostName,
                channel,
                queue,
                batchSize,
                pollDelay,
                deliveryDelay,
                authId,
                mqHeaders,
                consumeAsync,
                isArchivalEnabled,
                archivalSink,
                isExclusive,
                selector,
                messageType,
                retryTimeout
        );

        definition.setCheckpointFrequency(checkpointFrequency);
        definition.setCheckpointBehavior(checkpointBehavior);
        definition.setStaticHeaders(staticHeaders);

        if (definition.getResolvedPort() == null) {
            throw new URISyntaxException(uri,
                    "Malformed URI. The port is not defined, or not a valid integer");
        }

        return definition;
    }

    @Override
    public String getIdentifier() {
        return IBMMQ_P2P_SCHEME + "=>" + getQueueManagerName() + "/" + queue;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    public String getQueue() {
        return queue;
    }

    public int getBatchSize() {
        return batchSize;
    }

    @Override
    public String getDestinationName() {
        return getQueue();
    }

    @Override
    public String getClientId() {
        return null;
    }

    @Override
    public boolean useClientId() {
        return false;
    }

    @Override
    public String getUri() {
        return uri;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                getHostName(),
                getHostName(),
                getQueueManagerName(),
                queue,
                getChannel(),
                batchSize,
                isExclusive
        );
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        final var other = (IBMMQP2PDefinition) obj;
        return Objects.equals(this.getHostName(), other.getHostName())
                && Objects.equals(this.getQueueManagerName(), other.getQueueManagerName())
                && Objects.equals(this.queue, other.queue)
                && Objects.equals(this.getChannel(), other.getChannel())
                && Objects.equals(this.batchSize, other.batchSize)
                && Objects.equals(this.isExclusive, other.isExclusive)
                && Objects.equals(this.getCheckpointBehavior(), other.getCheckpointBehavior())
                && Objects.equals(this.getCheckpointFrequency(), other.getCheckpointFrequency())
                && Objects.equals(this.getAuthId(), other.getAuthId())
                && Objects.equals(this.getDeliveryDelay(), other.getDeliveryDelay())
                && Objects.equals(this.getPollDelay(), other.getPollDelay())
                && Objects.equals(this.getSelector(), other.getSelector())
                && Objects.equals(this.getCompletionBehavior(), other.getCompletionBehavior());
    }

    @Override
    public String toString() {
        return new StringJoiner(", ", IBMMQP2PDefinition.class.getSimpleName() + "[", "]")
                .add("hostKey=" + getHostName())
                .add("queueManager=" + getQueueManagerName())
                .add("queue=" + queue)
                .add("channel=" + getChannel())
                .add("mqHeaders=" + getMqHeaders())
                .add("batchSize=" + batchSize)
                .add("isExclusive=" + isExclusive)
                .add("checkpointBehavior=" + getCheckpointBehavior())
                .add("checkpointFrequency=" + getCheckpointFrequency())
                .add("authId=" + getAuthId())
                .toString();
    }

    public boolean isExclusive() {
        return isExclusive;
    }
}
