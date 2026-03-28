package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import com.flexiwms.platform.infrastructure.operation.consume.ConsumeCoordinator;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.timeout.IdleStateHandler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class TCPConnectionFactory {

    static Logger log = LogManager.getLogger(TCPConnectionFactory.class);
    private static final ConcurrentHashMap<String, TCPConnection> tcpConnectionCache;

    private TCPConnectionFactory() {
        throw new IllegalArgumentException("Utility class");
    }

    static {
        tcpConnectionCache = new ConcurrentHashMap<>();
    }

    public static void connect(QTCPDefinition def) {
        connect(def, null);
    }

    public static void connect(QTCPDefinition def, ConsumeCoordinator consumeCoordinator) {
        var conn = tcpConnectionCache.computeIfAbsent(
                def.getIdentifier(),
                val -> createConnection(def, new QTCPSocketHandler(def).setConsumeCoordinator(consumeCoordinator))
        );

        if (conn != null) {
            if (conn.getQtcpSocketHandler().getConsumeCoordinator() == null && consumeCoordinator != null) {
                conn.getQtcpSocketHandler().setConsumeCoordinator(consumeCoordinator);
            }

            if (TCPChannelUtil.getChannelContext(def.getIdentifier()) == null) {
                conn.connect();
            }
        }
    }

    public static TCPConnection getConnection(String identifier) {
        return tcpConnectionCache.get(identifier);
    }

    private static TCPConnection createConnection(QTCPDefinition def, QTCPSocketHandler qtcpSocketHandler) {
        try {
            log.debug("Attempting to create new tcp connection for remoteAddress={}", def::getIdentifier);

            EventLoopGroup group = new NioEventLoopGroup();
            final Bootstrap bootstrap = new Bootstrap();
            final QTCPEventHandler tcpEventHandler = new QTCPEventHandler();

            bootstrap
                    .group(group)
                    .channel(NioSocketChannel.class)
                    .remoteAddress(def.getHost(), def.getPort())
                    .option(ChannelOption.SO_KEEPALIVE, true)
                    .option(ChannelOption.TCP_NODELAY, true)
                    .attr(QTCPDefinition.EQUIPMENT_NAME, def.getIdentifier())
                    .handler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel socketChannel) {
                            ChannelPipeline pipeline = socketChannel.pipeline();
                            pipeline.addFirst(createIdleStateHandler(def));
                            pipeline.addLast(
                                    new TCPHeaderTrailerDecoder(def),
                                    new StringDecoder(),
                                    new TCPHeaderTrailerEncoder(def),
                                    tcpEventHandler,
                                    qtcpSocketHandler
                            );
                        }
                    });

            return new TCPConnection(
                    bootstrap,
                    new TCPReconnectListener(bootstrap, def.getReconnectDelay()),
                    qtcpSocketHandler
            );

        } catch (Exception e) {
            log.error("Exception occurred while creating connection to remoteAddress={}, cause={}",
                    def::getIdentifier,
                    () -> e);
        }
        return null;
    }

    private static IdleStateHandler createIdleStateHandler(QTCPDefinition def) {
        return new IdleStateHandler(
                def.getReadTimeout(),
                def.getWriteTimeout(),
                def.getAllTimeout(),
                TimeUnit.MILLISECONDS
        );
    }
}
