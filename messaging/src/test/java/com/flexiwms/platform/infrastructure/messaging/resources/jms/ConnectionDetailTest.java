package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import org.junit.jupiter.api.Test;

import javax.jms.Connection;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class ConnectionDetailTest {

    @Test
    void settersAndGetters() {
        Connection c1 = mock(Connection.class);
        Connection c2 = mock(Connection.class);
        AtomicBoolean alive = new AtomicBoolean(true);
        ConnectionDetail d = new ConnectionDetail(c1, alive);
        assertSame(c1, d.getConnection());
        assertSame(alive, d.isAlive());
        d.setConnection(c2);
        AtomicBoolean other = new AtomicBoolean(false);
        d.setAlive(other);
        assertSame(c2, d.getConnection());
        assertSame(other, d.isAlive());
    }
}
