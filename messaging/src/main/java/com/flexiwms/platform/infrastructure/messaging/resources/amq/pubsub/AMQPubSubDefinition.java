package com.flexiwms.platform.infrastructure.messaging.resources.amq.pubsub;

import com.flexiwms.platform.infrastructure.messaging.resources.amq.AMQDefinition;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSTopicDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import com.ibm.msg.client.wmq.common.CommonConstants;

import java.net.URISyntaxException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.flexiwms.platform.infrastructure.messaging.resources.amq.pubsub.AMQPubSubResource.AMQ_PUB_SUB_SCHEME;

public class AMQPubSubDefinition extends AMQDefinition implements JMSTopicDefinition {

    static {
        ResourceRegistry.registerOperation(AMQPubSubDefinition.class, AMQPubSubOperations::new);
    }

    private final String topicString;
    private final String subscriberName;
    private final String clientId;
    private final boolean isDurable;
    private final String uri;

    protected AMQPubSubDefinition(
            final String hostName,
            final String topicString,
            final String subscriberName,
            final int pollDelay,
            final int deliveryDelay,
            final String authId,
            final Map<String, String> mqHeaders,
            final boolean consumeAsync,
            final boolean isArchivalEnabled,
            final String archivalSink,
            final String selector,
            final String clientId,
            final boolean isDurable,
            final String messageType,
            final String transportType,
            final boolean isFailover,
            final int retryTimeoutInSeconds) {

        super(
                AMQ_PUB_SUB_SCHEME,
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

        this.topicString = topicString;
        this.subscriberName = subscriberName;
        this.clientId = clientId;
        this.isDurable = isDurable;
        this.uri = String.format("%s://%s/%s", AMQ_PUB_SUB_SCHEME, hostName, topicString);
    }

    protected static AMQPubSubDefinition parse(final String uri) throws URISyntaxException {
        final var updatedUri = validateAndParse(uri, AMQ_PUB_SUB_SCHEME);
        final var hostKey = updatedUri.getAuthority();
        final var parameters = ResourceUtil.parse(uri);
        final var baseParams = baseParameterParser(parameters);

        final var topicString = updatedUri.getPath().replace("/", "");
        final var subscriberName = parameters.getStringOrDefault("subscriberName", "");
        final var clientId = parameters.getStringOrDefault("clientId", null);
        final var isDurable = parameters.getBooleanOrDefault("isDurable", true);
        final var isShared = parameters.getBooleanOrDefault("isShared", false);
        final var transportType = parameters.getStringOrDefault("transportType", "tcp").toLowerCase();
        final var isFailover = parameters.getBooleanOrDefault("isFailover", false);
        final var retryTimeout = parameters.getIntegerOrDefault(
                "retryTimeout",
                CommonConstants.WMQ_CLIENT_RECONNECT_TIMEOUT_DEFAULT
        );

        final var definition = new AMQPubSubDefinition(
                hostKey,
                topicString,
                subscriberName,
                baseParams.getPollDelay(),
                baseParams.getDeliveryDelay(),
                baseParams.getAuthId(),
                baseParams.getHeaders(),
                baseParams.isConsumeAsync(),
                baseParams.isArchivalEnabled(),
                baseParams.getArchivalSink(),
                baseParams.getSelector(),
                clientId,
                isDurable,
                baseParams.getMessageType(),
                transportType,
                isFailover,
                retryTimeout
        );

        definition.setCheckpointBehavior(baseParams.getCheckpointBehavior());
        definition.setCheckpointFrequency(baseParams.getCheckpointFrequency());

        if (definition.getResolvedPort() == null || definition.getResolvedPort() <= 0) {
            throw new URISyntaxException(uri, "Malformed URI. The port is not defined, or not a valid integer");
        }

        if (isShared) {
            throw new URISyntaxException(uri, "Sharing is not supported by AMQ Classic 5.x and JMS 1.1");
        }

        return definition;
    }

    @Override
    public String getIdentifier() {
        return AMQ_PUB_SUB_SCHEME + "=>" + "/" + this.topicString;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    @Override
    public String getUri() {
        return this.uri;
    }

    @Override
    public String getQueueManagerName() {
        return null;
    }

    @Override
    public String getDestinationName() {
        return this.topicString;
    }

    @Override
    public String getChannel() {
        return null;
    }

    @Override
    public String getClientId() {
        return this.clientId;
    }

    @Override
    public boolean useClientId() {
        return this.isDurable;
    }

    @Override
    public boolean isShared() {
        return false;
    }

    @Override
    public boolean isDurable() {
        return this.isDurable;
    }

    @Override
    public String getSubscriberName() {
        return this.subscriberName;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                this.getHostName(),
                this.topicString,
                this.subscriberName,
                this.getPollDelay()
        );
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;

        final var other = (AMQPubSubDefinition) obj;

        return Objects.equals(this.getHostName(), other.getHostName())
                && Objects.equals(this.topicString, other.topicString)
                && Objects.equals(this.subscriberName, other.subscriberName)
                && Objects.equals(this.getPollDelay(), other.getPollDelay())
                && Objects.equals(this.getAuthId(), other.getAuthId())
                && Objects.equals(this.getDeliveryDelay(), other.getDeliveryDelay())
                && Objects.equals(this.getSelector(), other.getSelector())
                && Objects.equals(this.getCheckpointBehavior(), other.getCheckpointBehavior())
                && Objects.equals(this.getCheckpointFrequency(), other.getCheckpointFrequency())
                && Objects.equals(this.isDurable(), other.isDurable())
                && Objects.equals(this.isShared(), other.isShared());
    }
}
