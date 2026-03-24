package com.flexiwms.platform.infrastructure.sideaccess;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class SideAccessRegistration {

    private static final Logger log = LogManager.getLogger(SideAccessRegistration.class);

    static final ConcurrentHashMap<String, Function<Message, CompletableFuture<ConsumeResult>>> globalNameToPipelineMap =
            new ConcurrentHashMap<>();

    private SideAccessRegistration() {}

    public static void register(String name, Function<Message, CompletableFuture<ConsumeResult>> consumer) {
        log.info("Subscribing pipeline {} with side access.", name);
        globalNameToPipelineMap.put(name, consumer);
    }

    public static void deregister(String name) {
        globalNameToPipelineMap.remove(name);
        log.info("Pipeline {} unsubscribed from side access.", name);
    }

    public static String getAllRegisteredPipelines() {
        return globalNameToPipelineMap.keySet().toString();
    }
}
