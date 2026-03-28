package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import io.netty.channel.ChannelHandlerContext;

import java.util.concurrent.ConcurrentHashMap;

public class TCPChannelUtil {

    private static ConcurrentHashMap<String, ChannelHandlerContext> channelContextMap = new ConcurrentHashMap<>();

    private TCPChannelUtil() {
        throw new IllegalArgumentException("Utility class");
    }

    public static void addChannelContext(String channelName, ChannelHandlerContext ctx) {
        channelContextMap.computeIfAbsent(channelName, c -> ctx);
    }

    public static ChannelHandlerContext getChannelContext(String channelName) {
        return channelContextMap.get(channelName);
    }

    public static void removeChannelContext(String channelName) {
        channelContextMap.remove(channelName);
    }
}
