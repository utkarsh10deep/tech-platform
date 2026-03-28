package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFutureListener;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class TCPConnection {

    static Logger log = LogManager.getLogger(TCPConnection.class);

    private final Bootstrap bootstrap;
    private final TCPReconnectListener reconnectListener;
    private final QTCPSocketHandler qtcpSocketHandler;

    public TCPConnection(Bootstrap bootstrap,
                         TCPReconnectListener reconnectListener,
                         QTCPSocketHandler qtcpSocketHandler) {
        this.bootstrap = bootstrap;
        this.reconnectListener = reconnectListener;
        this.qtcpSocketHandler = qtcpSocketHandler;
    }

    private static final ChannelFutureListener CFL = future -> {
        String equipmentName = future.channel().attr(QTCPDefinition.EQUIPMENT_NAME).get();
    };

    public void connect() {
        log.info("Trying to establish connection...");
        bootstrap.connect().addListener(CFL).addListener(reconnectListener);
    }

    public QTCPSocketHandler getQtcpSocketHandler() {
        return qtcpSocketHandler;
    }
}
