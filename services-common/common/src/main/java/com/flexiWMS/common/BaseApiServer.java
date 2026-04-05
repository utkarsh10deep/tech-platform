package com.flexiwms.common;

import com.flexiwms.common.utils.FlexiWMSResourceUtil;
import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;
import com.flexiwms.platform.api.PlatformAPIServer;
import com.flexiwms.platform.api.config.PlatformAPISettings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class BaseApiServer extends PlatformAPIServer {

    private static final Logger log = LogManager.getLogger(BaseApiServer.class);
    private String name;

    protected BaseApiServer() {
        this.name = this.getClass().getSimpleName();
    }

    public PlatformAPISettings initApiServer() {
        log.info("Initializing Api Server:{}", name);
        return FlexiWMSResourceUtil.getDefaultPlatformApiSettings()
                .setTraceHeaders(PlatformTraceHeaders.getInstance())
                .setHealthCheckEnabled(true)
                .setApiHealthFun(() -> Boolean.TRUE);
    }
}
