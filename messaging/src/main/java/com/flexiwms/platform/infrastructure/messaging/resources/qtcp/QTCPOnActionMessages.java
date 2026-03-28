package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

public class QTCPOnActionMessages {

    private final boolean enableOnConnectNotify;
    private final String onConnectMessage;
    private final boolean enableOnDisconnectNotify;
    private final String onDisconnectMessage;
    private final boolean enableOnUnregisteredNotify;
    private final String onUnregisteredMessage;
    private final boolean enableOnErrorNotify;
    private final String onErrorMessage;
    private final boolean enableOnIdleStateNotify;
    private final String onIdleStateMessage;

    public QTCPOnActionMessages(String onConnectMessage,
                                String onDisconnectMessage,
                                String onUnregisteredMessage,
                                String onErrorMessage,
                                String onIdleStateMessage) {

        this.onConnectMessage = onConnectMessage;
        this.onDisconnectMessage = onDisconnectMessage;
        this.onUnregisteredMessage = onUnregisteredMessage;
        this.onErrorMessage = onErrorMessage;
        this.onIdleStateMessage = onIdleStateMessage;

        this.enableOnConnectNotify = onConnectMessage.length() > 0;
        this.enableOnDisconnectNotify = onDisconnectMessage.length() > 0;
        this.enableOnUnregisteredNotify = onUnregisteredMessage.length() > 0;
        this.enableOnErrorNotify = onErrorMessage.length() > 0;
        this.enableOnIdleStateNotify = onIdleStateMessage.length() > 0;
    }

    public String getOnConnectMessage() {
        return onConnectMessage;
    }

    public String getOnDisconnectMessage() {
        return onDisconnectMessage;
    }

    public String getOnUnregisteredMessage() {
        return onUnregisteredMessage;
    }

    public String getOnErrorMessage() {
        return onErrorMessage;
    }

    public String getOnIdleStateMessage() {
        return onIdleStateMessage;
    }

    public boolean getEnableOnConnectNotify() {
        return enableOnConnectNotify;
    }

    public boolean getEnableOnDisconnectNotify() {
        return enableOnDisconnectNotify;
    }

    public boolean getEnableOnUnregisteredNotify() {
        return enableOnUnregisteredNotify;
    }

    public boolean getEnableOnErrorNotify() {
        return enableOnErrorNotify;
    }

    public boolean getEnableOnIdleStateNotify() {
        return enableOnIdleStateNotify;
    }
}
