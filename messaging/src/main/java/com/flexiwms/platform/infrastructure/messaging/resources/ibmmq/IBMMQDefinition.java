package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq;


import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSDefinition;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;
import java.util.Objects;

public abstract class IBMMQDefinition extends ConsumableResourceDefinition implements JMSDefinition {

    private static final Logger log = LogManager.getLogger(IBMMQDefinition.class);

    private final String scheme;
    private final String hostName;
    private final String queueManagerName;
    private final String channel;
    private final Map<String, String> mqHeaders;
    private final String authId;
    private final int pollDelay;
    private final int deliveryDelay;
    private String resolvedHost;
    private Integer resolvedPort = -1;
    private final String selector;
    private final String messageType;
    private final int retryTimeoutInSeconds;

    protected IBMMQDefinition(final String scheme,
                              final String queueManagerName,
                              final String hostName,
                              final String channel,
                              final int pollDelay,
                              final int deliveryDelay,
                              final String authId,
                              final Map<String, String> mqHeaders,
                              final boolean consumeAsync,
                              final boolean isArchivalEnabled,
                              final String archivalSink,
                              final String selector,
                              final String messageType,
                              final int retryTimeoutInSeconds) {

        super(consumeAsync, isArchivalEnabled, archivalSink);

        this.scheme = scheme;
        this.hostName = hostName;
        this.queueManagerName = queueManagerName;
        this.channel = channel;
        this.mqHeaders = mqHeaders;
        this.pollDelay = pollDelay;
        this.deliveryDelay = deliveryDelay;
        this.authId = authId;
        this.selector = selector;
        this.messageType = messageType;
        this.retryTimeoutInSeconds = retryTimeoutInSeconds;

        this.resolveHostAndPort();
    }

    protected static URI validateAndParse(final String uri) throws URISyntaxException {
        final URI updatedUri;
        try {
            updatedUri = URI.create(uri);
        } catch (final Exception e) {
            final var error = String.format("Malformed uri. Exception=%s", e.getMessage());
            throw new URISyntaxException(uri, error);
        }
        return updatedUri;
    }

    private void resolveHostAndPort() {
        var host = Settings.getInstance().getHostLookup(this.hostName);
        var parts = host.split(":");
        this.resolvedHost = parts[0];

        if (parts.length == 2) {
            this.resolvedPort = ResourceUtil.tryParseInteger(parts[1]).orElse(null);
        }
    }

    public String getResolvedHost() {
        return this.resolvedHost;
    }

    public Integer getResolvedPort() {
        return this.resolvedPort;
    }

    @Override
    public String getScheme() {
        return scheme;
    }

    public String getQueueManagerName() {
        return queueManagerName;
    }

    public String getHostName() {
        return hostName;
    }

    public String getChannel() {
        return channel;
    }

    public Map<String, String> getMqHeaders() {
        return mqHeaders;
    }

    public int getPollDelay() {
        return pollDelay;
    }

    public String getAuthId() {
        return authId;
    }

    public int getDeliveryDelay() {
        return deliveryDelay;
    }

    public String getSelector() {
        return selector;
    }

    public String getMessageType() {
        return messageType;
    }

    @Override
    public int getRetryTimeoutInSeconds() {
        return retryTimeoutInSeconds;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;

        IBMMQDefinition that = (IBMMQDefinition) o;

        return pollDelay == that.pollDelay &&
                deliveryDelay == that.deliveryDelay &&
                retryTimeoutInSeconds == that.retryTimeoutInSeconds &&
                Objects.equals(scheme, that.scheme) &&
                Objects.equals(hostName, that.hostName) &&
                Objects.equals(queueManagerName, that.queueManagerName) &&
                Objects.equals(channel, that.channel) &&
                Objects.equals(mqHeaders, that.mqHeaders) &&
                Objects.equals(authId, that.authId) &&
                Objects.equals(resolvedHost, that.resolvedHost) &&
                Objects.equals(resolvedPort, that.resolvedPort) &&
                Objects.equals(selector, that.selector) &&
                Objects.equals(messageType, that.messageType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                super.hashCode(),
                scheme,
                hostName,
                queueManagerName,
                channel,
                mqHeaders,
                authId,
                pollDelay,
                deliveryDelay,
                resolvedHost,
                resolvedPort,
                selector,
                messageType,
                retryTimeoutInSeconds
        );
    }
}
