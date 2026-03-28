package com.flexiwms.platform.infrastructure.messaging.resources.amq.p2p;

import com.flexiwms.platform.infrastructure.messaging.resources.amq.AMQDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import com.ibm.msg.client.wmq.common.CommonConstants;

import java.net.URISyntaxException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;

import static com.flexiwms.platform.infrastructure.messaging.resources.amq.p2p.AMQP2PResource.AMQ_P2P_SCHEME;

public class AMQP2PDefinition extends AMQDefinition {

    static {
        ResourceRegistry.registerOperation(AMQP2PDefinition.class, AMQP2POperations::new);
    }

    private final String queue;
    private final Integer batchSize;
    private final String uri;

    protected AMQP2PDefinition(final String queue,
                               final String hostName,
                               final int batchSize,
                               final int pollDelay,
                               final int deliveryDelay,
                               final String authId,
                               final Map<String, String> mqHeaders,
                               final boolean consumeAsync,
                               final boolean isArchivalEnabled,
                               final String archivalSink,
                               final String selector,
                               final String messageType,
                               final String transportType,
                               final boolean isFailover,
                               final int retryTimeoutInSeconds) {
        super(
                AMQ_P2P_SCHEME,
                hostName,
                pollDelay,
                deliveryDelay,
                authId,
                mqHeaders,
                consumeAsync,
                isArchivalEnabled,
                archivalSink,
                selector,
                messageType,
                transportType,
                isFailover,
                retryTimeoutInSeconds
        );

        this.queue = queue;
        this.batchSize = batchSize;
        this.uri = String.format("%s://%s/%s", AMQ_P2P_SCHEME, hostName, queue);
    }

    protected static AMQP2PDefinition parse(final String uri) throws URISyntaxException {
        final var updatedUri = validateAndParse(uri, AMQ_P2P_SCHEME);
        final var hostName = updatedUri.getAuthority();
        final var parameters = ResourceUtil.parse(uri);
        final var baseParams = baseParameterParser(parameters);
        final var batchSize = parameters.getIntegerOrDefault("batchSize", 1);
        final var transportType = parameters.getStringOrDefault("transportType", "tcp").toLowerCase();
        final var isFailover = parameters.getBooleanOrDefault("isFailover", false);
        final var queue = updatedUri.getPath().replace("/", "");
        final var retryTimeout = parameters.getIntegerOrDefault(
                "retryTimeout",
                CommonConstants.WMQ_CLIENT_RECONNECT_TIMEOUT_DEFAULT
        );

        final var definition =
                new AMQP2PDefinition(
                        queue,
                        hostName,
                        batchSize,
                        baseParams.getPollDelay(),
                        baseParams.getDeliveryDelay(),
                        baseParams.getAuthId(),
                        baseParams.getHeaders(),
                        baseParams.isConsumeAsync(),
                        baseParams.isArchivalEnabled(),
                        baseParams.getArchivalSink(),
                        baseParams.getSelector(),
                        baseParams.getMessageType(),
                        transportType,
                        isFailover,
                        retryTimeout
                );

        definition.setCheckpointFrequency(baseParams.getCheckpointFrequency());
        definition.setCheckpointBehavior(baseParams.getCheckpointBehavior());

        if (definition.getResolvedPort() == null || definition.getResolvedPort() <= 0) {
            throw new URISyntaxException(uri, "Malformed URI. The port is not defined, or not a valid integer");
        }

        return definition;
    }

    @Override
    public String getIdentifier() {
        return AMQ_P2P_SCHEME + "=>" + "/" + this.queue;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    @Override
    public String getQueueManagerName() {
        return null;
    }

    @Override
    public String getDestinationName() {
        return this.queue;
    }

    public String getQueue() {
        return this.queue;
    }

    @Override
    public String getChannel() {
        return null;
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

    public int getBatchSize() {
        return this.batchSize;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                getHostName(),
                getDestinationName(),
                queue,
                batchSize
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

        final var other = (AMQP2PDefinition) obj;
        return Objects.equals(this.getHostName(), other.getHostName())
                && Objects.equals(this.queue, other.queue)
                && Objects.equals(this.batchSize, other.batchSize)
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
        return new StringJoiner(", ", AMQP2PDefinition.class.getSimpleName() + "[", "]")
                .add("hostKey='" + getHostName() + "'")
                .add("queue='" + queue + "'")
                .add("mqHeaders=" + getMqHeaders())
                .add("batchSize=" + batchSize)
                .add("checkpointBehavior=" + getCheckpointBehavior())
                .add("checkpointFrequency=" + getCheckpointFrequency())
                .add("authId='" + getAuthId() + "'")
                .toString();
    }
}
