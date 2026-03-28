package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

public record QTCPReconnectProperties(long reconnectDelay, long readTimeout, long writeTimeout, long allTimeout) {
}
