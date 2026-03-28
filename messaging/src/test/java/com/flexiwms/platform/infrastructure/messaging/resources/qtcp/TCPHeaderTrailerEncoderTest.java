package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class TCPHeaderTrailerEncoderTest {

    @Test
    void encodeWithoutHeaderWritesPayloadAndTrailer() throws URISyntaxException {
        QTCPDefinition def = (QTCPDefinition) new QTCPResource()
                .parse("qtcp://127.0.0.1:5000?trailer=Z");
        TCPHeaderTrailerEncoder enc = new TCPHeaderTrailerEncoder(def);
        EmbeddedChannel ch = new EmbeddedChannel(enc);
        ch.writeOutbound("ab");
        ByteBuf out = ch.readOutbound();
        try {
            assertEquals('a', out.readUnsignedByte());
            assertEquals('b', out.readUnsignedByte());
            assertEquals('Z', out.readUnsignedByte());
        } finally {
            out.release();
        }
    }

    @Test
    void messageHelperWrapsUtf8() {
        ByteBuf buf = TCPHeaderTrailerEncoder.message("xy");
        try {
            assertEquals("xy", buf.toString(StandardCharsets.UTF_8));
        } finally {
            buf.release();
        }
    }
}
