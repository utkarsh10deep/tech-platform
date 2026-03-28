package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import com.google.common.net.InetAddresses;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;
import io.netty.util.AttributeKey;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Objects;
import java.util.Optional;

public final class QTCPDefinition extends ConsumableResourceDefinition {

    static {
        ResourceRegistry.registerOperation(QTCPDefinition.class, QTCPOperations::new);
    }

    private final QTCPConnectionProperties connectionProperties;
    private final QTCPReconnectProperties reconnectProperties;
    private final QTCPOnActionMessages onActionMessages;
    private final String identifier;

    public static final AttributeKey<String> EQUIPMENT_NAME = AttributeKey.valueOf("equipment.name");
    private static final Logger log = LogManager.getLogger(QTCPDefinition.class);

    private QTCPDefinition(QTCPConnectionProperties connectionProperties,
                           QTCPReconnectProperties reconnectProperties,
                           QTCPOnActionMessages onActionMessages,
                           boolean consumeAsync) {
        super(consumeAsync);
        this.connectionProperties = connectionProperties;
        this.reconnectProperties = reconnectProperties;
        this.onActionMessages = onActionMessages;
        this.identifier = String.format("qtcp://%s:%s",
                connectionProperties.getHost(),
                connectionProperties.getPort());
    }

    static ResourceDefinition parse(final String uriString) throws URISyntaxException {
        final var uri = new URI(uriString);
        final var params = ResourceUtil.extractParameters(uriString);
        final var host = getHostName(uri.getHost());
        final var port = uri.getPort();

        final boolean useHeader = Optional.ofNullable(params.remove("useHeader"))
                .map(Boolean::parseBoolean)
                .orElse(false);

        final var header = Optional.ofNullable(params.remove("header"))
                .map(String::valueOf)
                .orElse("");

        final var trailer = Optional.ofNullable(params.remove("trailer"))
                .map(String::valueOf)
                .orElse("");

        final var reconnectDelay = Optional.ofNullable(params.remove("reconnectdelay"))
                .map(Long::valueOf)
                .orElse(2000L);

        final var readTimeout = Optional.ofNullable(params.remove("readtimeout"))
                .map(Long::valueOf)
                .orElse(60000L);

        final var writeTimeout = Optional.ofNullable(params.remove("writetimeout"))
                .map(Long::valueOf)
                .orElse(60000L);

        final var allTimeout = Optional.ofNullable(params.remove("alltimeout"))
                .map(Long::valueOf)
                .orElse(60000L);

        final var consumeAsync = Optional.ofNullable(params.remove("consumeasync"))
                .map(Boolean::parseBoolean)
                .orElse(true);

        final var selector = params.remove("selector");

        final var onConnectMessage = Optional.ofNullable(params.remove("onconnectmessage"))
                .map(String::valueOf)
                .orElse("");

        final var onDisconnectMessage = Optional.ofNullable(params.remove("ondisconnectmessage"))
                .map(String::valueOf)
                .orElse("");

        final var onUnregisteredMessage = Optional.ofNullable(params.remove("onunregisteredmessage"))
                .map(String::valueOf)
                .orElse("");

        final var onErrorMessage = Optional.ofNullable(params.remove("onerrormessage"))
                .map(String::valueOf)
                .orElse("");

        final var onIdleStateMessage = Optional.ofNullable(params.remove("onidlestatemessage"))
                .map(String::valueOf)
                .orElse("");

        final var staticHeaders = extractStaticHeadersFromUri(params);

        var tcpDefinition = new QTCPDefinition(
                new QTCPConnectionProperties(uriString, host, port, useHeader, header, trailer),
                new QTCPReconnectProperties(reconnectDelay, readTimeout, writeTimeout, allTimeout),
                new QTCPOnActionMessages(onConnectMessage, onDisconnectMessage,
                        onUnregisteredMessage, onErrorMessage, onIdleStateMessage),
                consumeAsync
        );

        tcpDefinition.setSelector(selector);
        tcpDefinition.setStaticHeaders(staticHeaders);

        return tcpDefinition;
    }

    String getHost() {
        return connectionProperties.getHost();
    }

    int getPort() {
        return connectionProperties.getPort();
    }

    boolean getUseHeader() {
        return connectionProperties.getUseHeader();
    }

    String getHeader() {
        return connectionProperties.getHeader();
    }

    String getTrailer() {
        return connectionProperties.getTrailer();
    }

    long getReconnectDelay() {
        return reconnectProperties.reconnectDelay();
    }

    long getReadTimeout() {
        return reconnectProperties.readTimeout();
    }

    long getWriteTimeout() {
        return reconnectProperties.writeTimeout();
    }

    long getAllTimeout() {
        return reconnectProperties.allTimeout();
    }

    String getOnConnectMessage() {
        return onActionMessages.getOnConnectMessage();
    }

    boolean getEnableOnConnectNotify() {
        return onActionMessages.getEnableOnConnectNotify();
    }

    String getOnDisconnectMessage() {
        return onActionMessages.getOnDisconnectMessage();
    }

    boolean getEnableOnDisconnectNotify() {
        return onActionMessages.getEnableOnDisconnectNotify();
    }

    String getOnUnregisteredMessage() {
        return onActionMessages.getOnUnregisteredMessage();
    }

    boolean getEnableOnUnregisteredNotify() {
        return onActionMessages.getEnableOnUnregisteredNotify();
    }

    String getOnErrorMessage() {
        return onActionMessages.getOnErrorMessage();
    }

    boolean getEnableOnErrorNotify() {
        return onActionMessages.getEnableOnErrorNotify();
    }

    String getOnIdleStateMessage() {
        return onActionMessages.getOnIdleStateMessage();
    }

    boolean getEnableOnIdleStateNotify() {
        return onActionMessages.getEnableOnIdleStateNotify();
    }

    @Override
    public String getIdentifier() {
        return identifier;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    @Override
    public String getScheme() {
        return QTCPResource.SCHEME;
    }

    @Override
    public String getUri() {
        return connectionProperties.getUriString();
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        QTCPDefinition that = (QTCPDefinition) obj;

        return
                Objects.equals(this.getHost(), that.getHost()) &&
                        Objects.equals(this.getPort(), that.getPort()) &&
                        Objects.equals(this.getUseHeader(), that.getUseHeader()) &&
                        Objects.equals(this.getHeader(), that.getHeader()) &&
                        Objects.equals(this.getTrailer(), that.getTrailer()) &&
                        Objects.equals(this.getReconnectDelay(), that.getReconnectDelay()) &&
                        Objects.equals(this.getReadTimeout(), that.getReadTimeout()) &&
                        Objects.equals(this.getWriteTimeout(), that.getWriteTimeout()) &&
                        Objects.equals(this.getAllTimeout(), that.getAllTimeout()) &&
                        Objects.equals(this.getEnableOnConnectNotify(), that.getEnableOnConnectNotify()) &&
                        Objects.equals(this.getOnConnectMessage(), that.getOnConnectMessage()) &&
                        Objects.equals(this.getEnableOnDisconnectNotify(), that.getEnableOnDisconnectNotify()) &&
                        Objects.equals(this.getOnDisconnectMessage(), that.getOnDisconnectMessage()) &&
                        Objects.equals(this.getEnableOnUnregisteredNotify(), that.getEnableOnUnregisteredNotify()) &&
                        Objects.equals(this.getOnUnregisteredMessage(), that.getOnUnregisteredMessage()) &&
                        Objects.equals(this.getEnableOnErrorNotify(), that.getEnableOnErrorNotify()) &&
                        Objects.equals(this.getOnErrorMessage(), that.getOnErrorMessage()) &&
                        Objects.equals(this.getEnableOnIdleStateNotify(), that.getEnableOnIdleStateNotify()) &&
                        Objects.equals(this.getOnIdleStateMessage(), that.getOnIdleStateMessage());
    }

    @Override
    public int hashCode() {
        return getIdentifier().hashCode();
    }

    public static String getHostName(String host) {
        try {
            if (!InetAddresses.isInetAddress(host)) {
                var inetAddress = InetAddress.getByName(host);
                host = inetAddress.getHostAddress();
            }
        } catch (UnknownHostException ignored) {
            log.debug("Exception while looking for older coordinator : {}", ignored);
        }
        return host;
    }
}
