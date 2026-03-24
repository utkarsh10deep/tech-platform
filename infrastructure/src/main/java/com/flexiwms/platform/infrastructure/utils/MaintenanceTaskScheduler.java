package com.flexiwms.platform.infrastructure.utils;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public class MaintenanceTaskScheduler {

    private static final MaintenanceTaskScheduler INSTANCE = new MaintenanceTaskScheduler();

    private final ScheduledExecutorService executor;

    private MaintenanceTaskScheduler() {

        ThreadFactory daemonThreadFactory = r -> {
            Thread thread = Executors.defaultThreadFactory().newThread(r);
            thread.setDaemon(true);
            thread.setName("Daemon-MaintenanceTaskScheduler-Thread");
            return thread;
        };

        this.executor = Executors.newSingleThreadScheduledExecutor(daemonThreadFactory);
        registerShutdownHook();
    }

    private void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }));
    }

    public static MaintenanceTaskScheduler getInstance() {
        return INSTANCE;
    }

    public ScheduledExecutorService getScheduledExecutorService() {
        return executor;
    }
}
