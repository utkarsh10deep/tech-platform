package com.flexiwms.platform.infrastructure.exceptions;

import com.lmax.disruptor.ExceptionHandler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class BasicDisruptorExceptionHandler<T> implements ExceptionHandler<T> {

    private static final Logger log = LogManager.getLogger(BasicDisruptorExceptionHandler.class);

    @Override
    public void handleEventException(Throwable throwable, long l, T o) {
        log.error("Exception occurred. Exception {}, StackTrace {}",
                () -> throwable, throwable::getStackTrace);
    }

    @Override
    public void handleOnStartException(Throwable throwable) {
        log.error("Exception started");
    }

    @Override
    public void handleOnShutdownException(Throwable ex) {
        log.error("Exception shutdown");
    }
}
