package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.pubsub;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.IBMMQDefinition;
import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSTopicDefinition;
import com.ibm.msg.client.wmq.common.CommonConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.pubsub.IBMMQPubSubResource.IBMMQ_PUB_SUB_SCHEME;

public class IBMMQPubSubDefinition extends IBMMQDefinition implements JMSTopicDefinition {

    private static final Logger log = LogManager.getLogger(IBMMQPubSubDefinition.class);

    static {
        ResourceRegistry.registerOperation(IBMMQPubSubDefinition.class, IBMMQPubSubOperations::new);
    }

    private final String topicString;
    private final String subscriberName;
    private final String clientId;
    private final boolean isDurable;
    private final boolean isShared;
    private final String uri;

    public IBMMQPubSubDefinition(final String queueManagerName,
                                 final String hostName,
                                 final String channel,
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
                                 final boolean isShared,
                                 final String messageType,
                                 final int retryTimeoutInSeconds) {

        super(
                IBMMQ_PUB_SUB_SCHEME,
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

        this.topicString = topicString;
        this.subscriberName = subscriberName;
        this.clientId = clientId;
        this.isDurable = isDurable;
        this.isShared = isShared;
        this.uri = String.format("%s://%s/%s?queueManager=%s&channel=%s",
                IBMMQ_PUB_SUB_SCHEME,
                hostName,
                getDestinationName(),
                queueManagerName,
                channel);
    }

    protected static IBMMQPubSubDefinition parse(final String uri) throws URISyntaxException {
        final var updatedUri = validateAndParse(uri);
        final var hostKey = updatedUri.getAuthority();
        final var parameters = ResourceUtil.parse(uri);

        final var topicString = updatedUri.getPath()
                .replace("/", "")
                .replace("*", "#");

        final var subscriberName = parameters.getStringOrDefault("subscriberName", "");
        final var queueManager = parameters.getStringOrDefault("queueManager", "");
        final var channel = parameters.getStringOrDefault("channel", "");
        final var headers = ResourceUtil.delimitedParameterToMap(";", ":",
                parameters.getStringOrDefault("headers", ""));
        final var consumeAsync = parameters.getBooleanOrDefault("consumeAsync", true);
        final var isArchivalEnabled = parameters.getBooleanOrDefault("archiveMessage", false);
        final var archivalSink = parameters.getStringOrDefault("archivalSink", null);
        final var pollDelay = parameters.getIntegerOrDefault("pollDelay", 500);
        final var deliveryDelay = parameters.getIntegerOrDefault("deliveryDelay", 0);
        final var authId = parameters.getStringOrDefault("authId", "");
        final var checkpointFrequency = parameters.getIntegerOrDefault("checkpointFrequency", 5000);
        final var selector = parameters.getStringOrDefault("selector", null);
        final var messageType = parameters.getStringOrDefault("messageType", "bytes").toLowerCase();
        final var clientId = parameters.getStringOrDefault("clientId", null);
        final var isDurable = parameters.getBooleanOrDefault("isDurable", true);
        final var isShared = parameters.getBooleanOrDefault("isShared", true);
        final var retryTimeout = parameters.getIntegerOrDefault("retryTimeout",
                CommonConstants.WMQ_CLIENT_RECONNECT_TIMEOUT_DEFAULT);

        final var checkpointBehavior = parameters.getString("checkpointBehavior")
                .map(String::toUpperCase)
                .map(CheckpointBehavior::valueOf)
                .orElse(CheckpointBehavior.AUTO);

        if (Strings.isNullOrEmpty(updatedUri.getHost())) {
            throw new URISyntaxException(uri, "Malformed URI. Host is missing");
        }

        if (Strings.isNullOrEmpty(queueManager)
                || Strings.isNullOrEmpty(channel)
                || Strings.isNullOrEmpty(topicString)) {
            final var error = String.format(
                    "IBMMQ-PubSub resource uri requires a QueueManager, Channel and TopicString uri=%s",
                    updatedUri);
            log.error(error);
            throw new URISyntaxException(uri, error);
        }

        final var staticHeaders = extractStaticHeadersFromUri(parameters);

        final var definition = new IBMMQPubSubDefinition(
                queueManager,
                hostKey,
                channel,
                topicString,
                subscriberName,
                pollDelay,
                deliveryDelay,
                authId,
                headers,
                consumeAsync,
                isArchivalEnabled,
                archivalSink,
                selector,
                clientId,
                isDurable,
                isShared,
                messageType,
                retryTimeout
        );

        definition.setCheckpointBehavior(checkpointBehavior);
        definition.setCheckpointFrequency(checkpointFrequency);
        definition.setStaticHeaders(staticHeaders);

        if (definition.getResolvedPort() == null) {
            throw new URISyntaxException(uri,
                    "Malformed URI. The port is not defined, or not a valid integer");
        }

        return definition;
    }

    @Override
    public String getIdentifier() {
        return IBMMQ_PUB_SUB_SCHEME + "=>" + getQueueManagerName() + "/" + topicString;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    public String getTopicString() {
        return topicString;
    }

    public String getSubscriberName() {
        return subscriberName;
    }

    @Override
    public String getDestinationName() {
        return getTopicString();
    }

    @Override
    public String getClientId() {
        return clientId;
    }

    public boolean isShared() {
        return isShared;
    }

    public boolean isDurable() {
        return isDurable;
    }

    @Override
    public boolean useClientId() {
        return isDurable && !isShared;
    }

    @Override
    public String getUri() {
        return uri;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        IBMMQPubSubDefinition that = (IBMMQPubSubDefinition) o;
        return isDurable == that.isDurable
                && isShared == that.isShared
                && Objects.equals(topicString, that.topicString)
                && Objects.equals(subscriberName, that.subscriberName)
                && Objects.equals(clientId, that.clientId)
                && Objects.equals(uri, that.uri);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                super.hashCode(),
                topicString,
                subscriberName,
                clientId,
                isDurable,
                isShared,
                uri
        );
    }
}
