package com.flexiWMS.common;

import com.flexiwms.platform.infrastructure.service.FlexiWMSService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class BaseService extends FlexiWMSService {

    private static final Logger log = LogManager.getLogger(BaseService.class);
    private String name;

    protected BaseService() {
        this.name = this.getClass().getSimpleName();
    }

    @Override
    protected void shutdown() {
        log.info("Shutting down application: {}", name);
    }
}
