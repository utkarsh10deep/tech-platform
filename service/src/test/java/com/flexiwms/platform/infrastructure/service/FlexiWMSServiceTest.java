package com.flexiwms.platform.infrastructure.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlexiWMSServiceTest {

    @Test
    void run_invokesInitAndStart() throws Exception {
        var service = new TestService();

        service.run();

        assertEquals(1, service.initCount);
        assertEquals(1, service.startCount);
    }

    @Test
    void runWithEarlyHealthCheck_invokesInitAndStart() throws Exception {
        var service = new TestService();

        service.runWithEarlyHealthCheck();

        assertEquals(1, service.initCount);
        assertEquals(1, service.startCount);
    }

    @Test
    void stop_marksServiceAsNotRunning() {
        var service = new TestService();

        assertTrue(service.isRunning());
        service.stop();

        assertFalse(service.isRunning());
    }

    private static final class TestService extends FlexiWMSService {
        int initCount;
        int startCount;

        private TestService() {
            this.blocking = false;
            this.startHealthServer = false;
        }

        @Override
        protected void init() {
            initCount++;
        }

        @Override
        protected void start() {
            startCount++;
        }

        @Override
        protected void shutdown() {
            // no-op for unit test
        }
    }
}
