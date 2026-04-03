package com.flexiwms.core.handlers;


import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.ws.rs.container.AsyncResponse;
import javax.ws.rs.container.TimeoutHandler;
import javax.ws.rs.core.Response;

public class AsyncTimeOutHandler implements TimeoutHandler {

    private static final Logger log = LogManager.getLogger(AsyncTimeOutHandler.class);
    private String requestId;

    public AsyncTimeOutHandler(String requestId) {
        this.requestId = requestId;
    }

    @Override
    public void handleTimeout(AsyncResponse asyncResponse) {
        asyncResponse.resume(Response.status(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode())
                .build());
        log.error("The requestId:{} has timed out", requestId);
    }
}
