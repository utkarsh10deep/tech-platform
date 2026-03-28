package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.ConnectException;
import java.util.concurrent.TimeUnit;

public class TCPReconnectListener implements ChannelFutureListener {

    static Logger log = LogManager.getLogger(TCPReconnectListener.class);

    private final Bootstrap bootstrap;
    private final long reconnectDelayTimeMillis;

    TCPReconnectListener(Bootstrap bootstrap, long reconnectDelayTimeMillis) {
        this.bootstrap = bootstrap;
        this.reconnectDelayTimeMillis = reconnectDelayTimeMillis;
    }

    private void scheduleReconnect(final ChannelFuture future) {
        future.channel().eventLoop().schedule(() -> {
            bootstrap.connect().addListener(this);
        }, reconnectDelayTimeMillis, TimeUnit.MILLISECONDS);
    }

    private void reconnectOnClose(final ChannelFuture future) {
        future.channel().closeFuture().addListener((ChannelFuture cf) -> {
            if (bootstrap.config().group().isShuttingDown()) {
                log.debug("Will not reconnect since connection is shutting down, remoteAddress={}",
                        bootstrap.config().remoteAddress());
                return;
            }

            cf.channel().eventLoop().schedule(() -> {
                bootstrap.connect().addListener(this);
            }, reconnectDelayTimeMillis, TimeUnit.MILLISECONDS);
        });
    }

    @Override
    public void operationComplete(ChannelFuture future) throws Exception {
        if (!future.isSuccess()) {
            if (future.cause() instanceof ConnectException) {
                log.error("connection failed, cause={}, remoteAddress={}",
                        future.cause().getMessage(),
                        bootstrap.config().remoteAddress());
            } else {
                log.error("connection failed with unchecked exception, cause={}, remoteAddress={}",
                        future.cause().getMessage(),
                        bootstrap.config().remoteAddress());
            }
            scheduleReconnect(future);
        } else {
            log.info("connection successful, remoteAddress={}",
                    bootstrap.config().remoteAddress());
            reconnectOnClose(future);
        }
    }
}
