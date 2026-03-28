package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import io.netty.channel.ChannelHandlerContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class TCPChannelUtilTest {

    @Mock
    private ChannelHandlerContext ctx;

    @AfterEach
    void clearMap() throws Exception {
        Field f = TCPChannelUtil.class.getDeclaredField("channelContextMap");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        ConcurrentHashMap<String, ChannelHandlerContext> map =
                (ConcurrentHashMap<String, ChannelHandlerContext>) f.get(null);
        map.clear();
    }

    @Test
    void addGetRemoveRoundTrip() {
        TCPChannelUtil.addChannelContext("n1", ctx);
        assertSame(ctx, TCPChannelUtil.getChannelContext("n1"));
        TCPChannelUtil.removeChannelContext("n1");
        assertSame(null, TCPChannelUtil.getChannelContext("n1"));
    }

    @Test
    void utilityClassConstructorThrows() throws Exception {
        var ctor = TCPChannelUtil.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        assertThrows(Exception.class, () -> ctor.newInstance());
    }
}
