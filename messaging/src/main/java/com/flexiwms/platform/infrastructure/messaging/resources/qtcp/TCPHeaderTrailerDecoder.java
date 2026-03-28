package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ReplayingDecoder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.util.List;

public class TCPHeaderTrailerDecoder extends ReplayingDecoder<TCPHeaderTrailerDecoder.State> {

    static Logger log = LogManager.getLogger(TCPHeaderTrailerDecoder.class);
    private byte header;
    private final byte trailer;
    private final boolean useHeader;

    public TCPHeaderTrailerDecoder(QTCPDefinition def) {
        super(State.HEADER);
        this.useHeader = def.getUseHeader();
        if (useHeader) {
            this.header = def.getHeader().getBytes(StandardCharsets.UTF_8)[0];
        }
        this.trailer = def.getTrailer().getBytes(StandardCharsets.UTF_8)[0];
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf buf, List<Object> out) {
        switch (state()) {
            case HEADER:
                if (useHeader) {
                    byte msgHeader = buf.readByte();
                    if (header != msgHeader) {
                        log.error("received invalid header format:{}, configured Header:{}",
                                () -> String.valueOf(msgHeader),
                                () -> header
                        );
                        break;
                    }
                }
                checkpoint(State.BODY);
            case BODY:
                int index = buf.forEachByte(value -> value != trailer);
                ByteBuf frame = buf.readBytes(index - buf.readerIndex());
                checkpoint(State.TRAILER);
                out.add(frame);
            case TRAILER:
                buf.skipBytes(1);
                if (useHeader) {
                    checkpoint(State.HEADER);
                } else {
                    checkpoint(State.BODY);
                }
                break;
            default:
                throw new NonTransientException("TCP Decoder shouldn't reach here");
        }
    }

    enum State {
        HEADER,
        BODY,
        TRAILER
    }
}
