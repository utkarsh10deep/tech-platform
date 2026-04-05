package com.flexiwms.platform.infrastructure.service;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.healthcheck.Configuration;
import com.flexiwms.platform.infrastructure.healthcheck.FlexiWMSHealthApiService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

public abstract class FlexiWMSService {

    private static final Logger log = LogManager.getLogger(FlexiWMSService.class);

    protected boolean startHealthServer = false;
    protected boolean blocking = true;

    private volatile boolean keepRunning = true;

    protected abstract void init();

    public void run() throws Exception {
        init();
        doStart();
    }

    public void runWithEarlyHealthCheck() throws Exception {
        init();
        doStartWithEarlyHealthCheck();
    }

    private void doStart() throws Exception {
        start();
        startHealthServer();
        if (blocking || Boolean.getBoolean(Configuration.getHealthServerBlocking())) {
            Thread.currentThread().join();
        }
    }

    private void doStartWithEarlyHealthCheck() throws Exception {
        startHealthServer();
        start();
        if (blocking || Boolean.getBoolean(Configuration.getHealthServerBlocking())) {
            Thread.currentThread().join();
        }
    }

    private void startHealthServer() throws IOException {
        if (startHealthServer || Boolean.getBoolean(Configuration.getHealthServerEnabled())) {
            FlexiWMSHealthApiService.createAndStartHealthServer();
            log.info("Service {} is up and running.", Settings.getInstance().getAppName());
        }
    }

    protected abstract void start() throws Exception;

    protected abstract void shutdown();

    public void stop() {
        keepRunning = false;
    }

    public boolean isRunning() {
        return keepRunning;
    }
}
