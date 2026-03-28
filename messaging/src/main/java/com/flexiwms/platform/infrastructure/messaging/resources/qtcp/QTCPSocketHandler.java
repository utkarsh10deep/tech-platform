package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;


import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeCoordinator;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.SocketAddress;
import java.util.List;

import static com.flexiwms.platform.infrastructure.operation.OperationConstants.START_TIME;

@ChannelHandler.Sharable
public class QTCPSocketHandler extends SimpleChannelInboundHandler<String> {

    private static final Logger log = LogManager.getLogger(QTCPSocketHandler.class);
    private static final List<IdleState> reconnectStates = List.of(
            IdleState.READER_IDLE,
            IdleState.WRITER_IDLE,
            IdleState.ALL_IDLE
    );

    private ConsumeCoordinator consumeCoordinator;
    private final QTCPDefinition def;

    public QTCPSocketHandler(QTCPDefinition def) {
        this.def = def;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String message) {
        log.debug("Message '{}' received from remoteAddress={}", () -> message, () -> ctx.channel().remoteAddress());
        try {
            consumeCoordinator.publish(buildMessage(message));
        } catch (NullPointerException ex) {
            log.error("NullPointerException occurred while reading msg from tcp channel: {}", () -> ex);
        } catch (Exception ex) {
            log.error("Exception occurred while reading msg from tcp channel: {}", () -> ex);
        }
    }

    public static ChannelFuture writeAndFlush(ChannelHandlerContext ctx, Message message) {
        try {
            ChannelFuture cf = ctx.writeAndFlush(new String(message.getData()));
            ctx.flush();
            return cf;
        } catch (Exception ex) {
            log.error("Exception occurred when writing to remoteAddress={}, {}", () -> ctx.channel().remoteAddress(), () -> ex);
        }
        return null;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        TCPChannelUtil.addChannelContext(getIdentifier(ctx.channel().remoteAddress()), ctx);
        log.info("Connected to remoteAddress={}", () -> ctx.channel().remoteAddress());

        if (def.getEnableOnConnectNotify()) {
            log.info("Sending onConnectMessage: {}", def::getOnConnectMessage);
            consumeCoordinator.publish(buildMessage(def.getOnConnectMessage()));
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        TCPChannelUtil.removeChannelContext(getIdentifier(ctx.channel().remoteAddress()));
        log.info("Disconnected from remoteAddress={}", () -> ctx.channel().remoteAddress());

        if (def.getEnableOnDisconnectNotify()) {
            log.info("Sending onDisconnectMessage: {}", def::getOnDisconnectMessage);
            consumeCoordinator.publish(buildMessage(def.getOnDisconnectMessage()));
        }
    }

    @Override
    public void channelUnregistered(ChannelHandlerContext ctx) throws Exception {
        super.channelUnregistered(ctx);
        log.warn("Connection unregistered, remoteAddress={}", () -> ctx.channel().remoteAddress());

        if (def.getEnableOnUnregisteredNotify()) {
            log.info("Sending onUnregisteredMessage: {}", def::getOnUnregisteredMessage);
            consumeCoordinator.publish(buildMessage(def.getOnUnregisteredMessage()));
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("Exception Caught, remoteAddress={}, reason={}", () -> ctx.channel().remoteAddress(), () -> cause);
        super.exceptionCaught(ctx, cause);

        if (def.getEnableOnErrorNotify()) {
            log.info("Sending onErrorMessage: {}", def::getOnErrorMessage);
            consumeCoordinator.publish(buildMessage(def.getOnErrorMessage()));
        }
    }

    @Override
    public void userEventTriggered(final ChannelHandlerContext ctx, final Object evt) throws Exception {
        if (evt instanceof IdleStateEvent idleStateEvent && reconnectStates.contains(idleStateEvent.state())) {
            log.error("{} event triggered, closing connection: {}",
                    () -> idleStateEvent.state().name(),
                    () -> ctx.channel().remoteAddress()
            );
            ctx.close();
            TCPChannelUtil.removeChannelContext(getIdentifier(ctx.channel().remoteAddress()));

            if (def.getEnableOnIdleStateNotify()) {
                log.info("Sending onIdleStateMessage: {}", def::getOnIdleStateMessage);
                consumeCoordinator.publish(buildMessage(def.getOnIdleStateMessage()));
            }
        }

        super.userEventTriggered(ctx, evt);
    }

    private String getIdentifier(SocketAddress remoteAddress) {
        String remoteAddressString = remoteAddress.toString();
        String hostAndPort = remoteAddressString.contains("/") ? remoteAddressString.split("/")[1] : remoteAddressString;
        return String.format("%s://%s", QTCPResource.SCHEME, hostAndPort);
    }

    private Message buildMessage(String message) {
        return MessagePool.getInstance().get()
                .setId(UUIDUtil.newUUIDWithoutDashes())
                .addMetadata(START_TIME, DateTimeUtil.getUtcNow())
                .setData(message.getBytes());
    }

    public ConsumeCoordinator getConsumeCoordinator() {
        return consumeCoordinator;
    }

    public QTCPSocketHandler setConsumeCoordinator(ConsumeCoordinator consumeCoordinator) {
        this.consumeCoordinator = consumeCoordinator;
        return this;
    }
}
