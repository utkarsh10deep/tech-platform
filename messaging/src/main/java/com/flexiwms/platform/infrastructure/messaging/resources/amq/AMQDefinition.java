package com.flexiwms.platform.infrastructure.messaging.resources.amq;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSDefinition;
import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import org.apache.activemq.ScheduledMessage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;

public abstract class AMQDefinition extends ConsumableResourceDefinition implements JMSDefinition {

    private static final Logger LOGGER = LogManager.getLogger(AMQDefinition.class);

    private final String transportType;
    private final boolean isFailover;
    private final String resolvedUri;
    private final String scheme;
    private final String hostName;
    protected Map<String, String> mqHeaders;
    private final String authId;
    private final int pollDelay;
    private final int deliveryDelay;
    private String resolvedHost;
    private Integer resolvedPort = -1;
    private final String selector;
    private final String messageType;
    private final int retryTimeoutInSeconds;

    protected AMQDefinition(final String scheme,
                            final String hostName,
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

        super(consumeAsync, isArchivalEnabled, archivalSink);

        this.scheme = scheme;
        this.hostName = hostName;
        this.pollDelay = pollDelay;
        this.deliveryDelay = deliveryDelay;
        this.authId = authId;
        this.mqHeaders = mqHeaders;
        this.selector = selector;
        this.messageType = messageType;

        this.resolveHostAndPort();
        this.retryTimeoutInSeconds = retryTimeoutInSeconds;

        if (deliveryDelay > 0) {
            if (mqHeaders.isEmpty()) {
                final var headers = new HashMap<String, String>();
                headers.put(ScheduledMessage.AMQ_SCHEDULED_DELAY, String.valueOf(deliveryDelay));
                this.setMqHeaders(headers);
            } else {
                this.getMqHeaders()
                        .computeIfAbsent(ScheduledMessage.AMQ_SCHEDULED_DELAY,
                                k -> String.valueOf(deliveryDelay));
            }
        }

        this.isFailover = isFailover;
        this.transportType = transportType;

        this.resolvedUri = this.isFailover
                ? String.format("failover:(%s://%s:%s)",
                this.getTransportType(),
                this.getResolvedHost(),
                this.getResolvedPort())
                : String.format("%s://%s:%s",
                this.getTransportType(),
                this.getResolvedHost(),
                this.getResolvedPort());
    }

    public String getTransportType() {
        return this.transportType;
    }

    public boolean isFailover() {
        return this.isFailover;
    }

    public String getResolvedUri() {
        return this.resolvedUri;
    }

    public Map<String, String> getMqHeaders() {
        return this.mqHeaders;
    }

    protected static AMQParameters baseParameterParser(final ResourceUtil.ParsedResourceDefinition params) {
        return new AMQParameters()
                .setConsumeAsync(params.getBooleanOrDefault("consumeAsync", true))
                .setIsArchivalEnabled(params.getBooleanOrDefault("archiveMessage", false))
                .setPollDelay(params.getIntegerOrDefault("pollDelay", 500))
                .setDeliveryDelay(params.getIntegerOrDefault("deliveryDelay", 0))
                .setCheckpointBehavior(params.getString("checkpointBehavior")
                        .map(String::toUpperCase)
                        .map(CheckpointBehavior::valueOf)
                        .orElse(CheckpointBehavior.AUTO))
                .setCheckpointFrequency(params.getIntegerOrDefault("checkpointFrequency", 5000))
                .setAuthId(params.getStringOrDefault("authId", ""))
                .setSelector(params.getStringOrDefault("selector", null))
                .setMessageType(params.getStringOrDefault("messageType", "bytes").toLowerCase())
                .setArchivalSink(params.getStringOrDefault("archivalSink", null))
                .setHeaders(ResourceUtil.delimitedParameterToMap(
                        ";",
                        ";",
                        params.getStringOrDefault("headers", "")
                ));
    }

    protected static URI validateAndParse(final String uri, final String requiredScheme) throws URISyntaxException {
        final URI updatedUri;
        try {
            updatedUri = URI.create(uri);
        } catch (final Exception e) {
            final var error = String.format("Malformed Uri. Exception=%s", e.getMessage());
            throw new URISyntaxException(uri, error);
        }

        if (updatedUri.getHost() == null || updatedUri.getHost().isBlank()) {
            throw new URISyntaxException(uri, "Malformed URI. Host is missing");
        } else if (updatedUri.getPath() == null || updatedUri.getPath().isBlank()) {
            throw new URISyntaxException(uri, requiredScheme + " resource uri is missing destination| uri=" + uri);
        } else if (updatedUri.getScheme() == null || !updatedUri.getScheme().equals(requiredScheme)) {
            throw new URISyntaxException(uri, requiredScheme + " scheme required");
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

    public String getHostName() {
        return this.hostName;
    }

    @Override
    public String getScheme() {
        return this.scheme;
    }

    public String getResolvedHost() {
        return this.resolvedHost;
    }

    public Integer getResolvedPort() {
        return this.resolvedPort;
    }

    public int getDeliveryDelay() {
        return this.deliveryDelay;
    }

    public int getPollDelay() {
        return this.pollDelay;
    }

    public String getAuthId() {
        return this.authId;
    }

    public AMQDefinition setMqHeader(String key, String value) {
        this.mqHeaders.put(key, value);
        return this;
    }

    public AMQDefinition setMqHeaders(Map<String, String> headers) {
        this.mqHeaders = headers;
        return this;
    }

    public String getSelector() {
        return this.selector;
    }

    public String getMessageType() {
        return this.messageType;
    }

    @Override
    public int getRetryTimeoutInSeconds() {
        return retryTimeoutInSeconds;
    }
}
