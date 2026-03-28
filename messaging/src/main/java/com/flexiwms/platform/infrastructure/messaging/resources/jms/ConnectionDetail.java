package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import javax.jms.Connection;
import java.util.concurrent.atomic.AtomicBoolean;

public class ConnectionDetail {

    private Connection connection;
    private AtomicBoolean isAlive;

    public ConnectionDetail(Connection connection, AtomicBoolean isAlive) {
        this.connection = connection;
        this.isAlive = isAlive;
    }

    public Connection getConnection() {
        return connection;
    }

    public ConnectionDetail setConnection(Connection connection) {
        this.connection = connection;
        return this;
    }

    public AtomicBoolean isAlive() {
        return isAlive;
    }

    public ConnectionDetail setAlive(AtomicBoolean alive) {
        isAlive = alive;
        return this;
    }
}
