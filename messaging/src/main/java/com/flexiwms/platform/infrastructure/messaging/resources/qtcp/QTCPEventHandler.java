package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@ChannelHandler.Sharable
public class QTCPEventHandler extends ChannelInboundHandlerAdapter {

    static Logger log = LogManager.getLogger(QTCPEventHandler.class);
    private ChannelHandlerContext ctx;

    void channelEvent(final Object event) {
        if (this.ctx == null) {
            log.error("no context is associated with the event handler, event={}", event);
            return;
        }
        log.debug("firing user event, event={}", () -> event);
        ctx.fireUserEventTriggered(event);
    }
}
