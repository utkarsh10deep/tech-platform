package com.flexiwms.platform.infrastructure.healthcheck;

import com.flexiwms.platform.infrastructure.resources.http.HttpMethod;
import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;
import com.sun.net.httpserver.HttpHandler;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.util.internal.StringUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.OutputStream;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class FlexiWMSHealthServerManager {

    private static final Logger log = LogManager.getLogger(FlexiWMSHealthServerManager.class);

    private final TreeMap<String, String> apiInfo;
    private final HttpServerWrapper serverWrapper;

    public FlexiWMSHealthServerManager(int serverPort) throws IOException {
        apiInfo = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        this.serverWrapper = new HttpServerWrapper(serverPort);
    }

    public void start() {
        serverWrapper.start();
    }

    public String addEndpoint(String description,
                              HttpHandler httpHandler,
                              String key,
                              String fallbackPath) {

        var effectivePath = EnvironmentUtils.getSystemPropertyWithFallback(
                String.class,
                key,
                fallbackPath
        );

        addEndpoint(description, httpHandler, effectivePath);

        return effectivePath;
    }

    private boolean isPathValidForNewEndpoint(String path) {
        return !StringUtil.isNullOrEmpty(path) && !apiInfo.containsKey(path);
    }

    public void addEndpoint(String description,
                            HttpHandler httpHandler,
                            String path) {

        if (isPathValidForNewEndpoint(path)) {

            log.info("Adding endpoint {} description: '{}'", path, description);

            apiInfo.put(path, description);
            serverWrapper.createContext(path, httpHandler);

        } else {
            log.warn("Endpoint {} not valid for addition!", path);
        }
    }

    public String getAllEndpoints() {
        return apiInfo.entrySet()
                .stream()
                .map(entry -> entry.getKey() + " : " + entry.getValue())
                .collect(Collectors.joining("\n"));
    }

    public final HttpHandler listEndpointsHttpHandler = (exchange -> {

        if (HttpMethod.GET.toString().equals(exchange.getRequestMethod())) {

            var response = getAllEndpoints();

            exchange.sendResponseHeaders(
                    HttpResponseStatus.OK.code(),
                    response.getBytes().length
            );

            OutputStream output = exchange.getResponseBody();
            output.write(response.getBytes());
            output.flush();

        } else {

            exchange.sendResponseHeaders(
                    HttpResponseStatus.METHOD_NOT_ALLOWED.code(),
                    -1
            );
        }

        exchange.close();
    });
}
