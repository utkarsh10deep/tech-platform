package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import io.netty.util.CharsetUtil;

import java.nio.charset.StandardCharsets;

public class TCPHeaderTrailerEncoder extends MessageToByteEncoder<String> {

    private byte header;
    private final byte trailer;
    private final boolean useHeader;

    public TCPHeaderTrailerEncoder(QTCPDefinition def) {
        useHeader = def.getUseHeader();
        if (useHeader) {
            this.header = def.getHeader().getBytes(StandardCharsets.UTF_8)[0];
        }
        this.trailer = def.getTrailer().getBytes(StandardCharsets.UTF_8)[0];
    }

    @Override
    protected void encode(ChannelHandlerContext ctx, String msg, ByteBuf out) {
        if (useHeader) {
            out.writeByte(header);
        }
        out.writeBytes(message(msg));
        out.writeByte(trailer);
    }

    public static ByteBuf message(String msg) {
        return Unpooled.wrappedBuffer(msg.getBytes(CharsetUtil.UTF_8));
    }
}
