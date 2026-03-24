package com.flexiwms.platform.infrastructure.utils;


import com.flexiwms.platform.infrastructure.function.ActionEx;
import com.flexiwms.platform.infrastructure.function.SupplierEx;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.atomic.AtomicBoolean;

public class ThreadUtil {

    private static final Logger log = LogManager.getLogger(ThreadUtil.class);

    private ThreadUtil() {
    }

    public static boolean sleepCurrentThread(final long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        return true;
    }

    public static <Ex extends Throwable> void locked(final String operation,
                                                     final AtomicBoolean lock,
                                                     final ActionEx<Ex> action) throws Ex {

        final var start = System.nanoTime();

        while (!lock.compareAndSet(false, true)) {
        }

        final var end = System.nanoTime() - start;

        log.trace("Time spent acquiring lock={} nanoseconds for operation={}",
                end, operation);

        try {
            action.invoke();
        } finally {
            lock.set(false);
        }
    }

    public static <T, Ex extends Throwable> T locked(final String operation,
                                                     final AtomicBoolean lock,
                                                     final SupplierEx<T, Ex> supplier) throws Ex {

        final var start = System.nanoTime();

        while (!lock.compareAndSet(false, true)) {
        }

        final var end = System.nanoTime() - start;

        log.trace("Time spent acquiring lock={} nanoseconds for operation={}",
                end, operation);

        try {
            return supplier.get();
        } finally {
            lock.set(false);
        }
    }
}
