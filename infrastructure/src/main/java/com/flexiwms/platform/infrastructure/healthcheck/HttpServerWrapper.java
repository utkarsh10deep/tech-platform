package com.flexiwms.platform.infrastructure.healthcheck;

import com.flexiwms.platform.infrastructure.Settings;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.InetSocketAddress;

public class HttpServerWrapper {

    private static final Logger log = LogManager.getLogger(HttpServerWrapper.class);

    private final HttpServer server;

    private static final String HTTP = "http://";

    HttpServerWrapper(int serverPort) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(serverPort), 0);
        server.setExecutor(null); // creates a default executor

        log.info("created http server at {}",
                () -> HTTP + Settings.getInstance().getIPAddress() + ":" + serverPort);
    }

    public void start() {
        server.start();
        log.info("FlexiWMS server started listening on port {}.", server.getAddress().getPort());
    }

    public void createContext(String path, HttpHandler handler) {
        server.createContext(path, handler);
    }
}