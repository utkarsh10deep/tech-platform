package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DaemonThreadFactoryTest {

    @Test
    void newThread_isDaemon_andNamedWithPrefix() throws Exception {
        DaemonThreadFactory f = new DaemonThreadFactory("test-pool");
        CountDownLatch started = new CountDownLatch(1);
        Thread t = f.newThread(() -> {
            started.countDown();
        });
        assertTrue(t.getName().startsWith("test-pool-"));
        assertTrue(t.isDaemon());
        t.start();
        assertTrue(started.await(2, TimeUnit.SECONDS));
        t.join(2000);
    }

    @Test
    void newThread_incrementsCounter() {
        DaemonThreadFactory f = new DaemonThreadFactory("x");
        Thread a = f.newThread(() -> {});
        Thread b = f.newThread(() -> {});
        assertTrue(a.getName().endsWith("-1"));
        assertTrue(b.getName().endsWith("-2"));
    }
}
