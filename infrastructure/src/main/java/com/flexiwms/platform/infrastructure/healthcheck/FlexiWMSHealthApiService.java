package com.flexiwms.platform.infrastructure.healthcheck;

import com.flexiwms.platform.infrastructure.resources.http.HttpMethod;
import com.flexiwms.platform.infrastructure.sideaccess.SideAccessApi;
import com.flexiwms.platform.infrastructure.sysinfo.FlexiWMSSystemInfoApiService;
import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;
import com.sun.net.httpserver.HttpHandler;
import io.netty.handler.codec.http.HttpResponseStatus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.OutputStream;

import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.getDefaultHealthEndpoint;
import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.getDefaultServerPort;
import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.getHealthResponse;
import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.getHealthServerPort;
import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.getServiceHealthEndpoint;
import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.getServiceLogLevelUpdateEndpoint;
import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.getServiceReadinessEndpoint;

public abstract class FlexiWMSHealthApiService {

    private static final Logger log = LogManager.getLogger(FlexiWMSHealthApiService.class);

    // as soon as this gets true, the readiness endpoint will start returning success
    private static volatile boolean readinessEndpointStatus = false;

    private static FlexiWMSHealthServerManager serverManager;

    private FlexiWMSHealthApiService() {
    }

    private static final HttpHandler healthcheckHttpHandler = (exchange -> {

        if (HttpMethod.GET.toString().equals(exchange.getRequestMethod())) {

            exchange.sendResponseHeaders(
                    HttpResponseStatus.OK.code(),
                    getHealthResponse().getBytes().length
            );

            OutputStream output = exchange.getResponseBody();
            output.write(getHealthResponse().getBytes());
            output.flush();

        } else {
            exchange.sendResponseHeaders(
                    HttpResponseStatus.METHOD_NOT_ALLOWED.code(),
                    -1
            );
        }

        exchange.close();
    });

    private static final HttpHandler readinessHttpHandler = (exchange -> {

        if (HttpMethod.GET.toString().equals(exchange.getRequestMethod())) {

            if (readinessEndpointStatus) {

                exchange.sendResponseHeaders(
                        HttpResponseStatus.OK.code(),
                        getHealthResponse().getBytes().length
                );

                OutputStream output = exchange.getResponseBody();
                output.write(getHealthResponse().getBytes());
                output.flush();

            } else {

                exchange.sendResponseHeaders(
                        HttpResponseStatus.INTERNAL_SERVER_ERROR.code(),
                        -1
                );
            }

        } else {

            exchange.sendResponseHeaders(
                    HttpResponseStatus.METHOD_NOT_ALLOWED.code(),
                    -1
            );
        }

        exchange.close();
    });

    public static void createAndStartHealthServer() throws IOException {

        if (serverManager == null) {

            var serverPort = EnvironmentUtils.getSystemPropertyWithFallback(
                    Integer.class,
                    getHealthServerPort(),
                    getDefaultServerPort()
            );

            serverManager = new FlexiWMSHealthServerManager(serverPort);

            var primaryHealthEndpoint = serverManager.addEndpoint(
                    "Health endpoint.",
                    healthcheckHttpHandler,
                    getServiceHealthEndpoint(),
                    getDefaultHealthEndpoint()
            );

            addSecondaryHealthEndpoints(primaryHealthEndpoint);

            serverManager.start();

            log.info(
                    "Started the Health Server endpoints:\n {}",
                    serverManager.getAllEndpoints()
            );
        }
    }

    public static void addSecondaryHealthEndpoints(String primaryHealthEndpoint) {

        serverManager.addEndpoint(
                "Readiness endpoint.",
                readinessHttpHandler,
                getServiceReadinessEndpoint(),
                null
        );

        serverManager.addEndpoint(
                "SysInfo endpoint.",
                FlexiWMSSystemInfoApiService.sysInfoHttpHandler,
                primaryHealthEndpoint + "/sysinfo"
        );

        serverManager.addEndpoint(
                "UpdateLogLevel endpoint.",
                FlexiWMSSystemInfoApiService.logLevelUpdateHttpHandler,
                getServiceLogLevelUpdateEndpoint(),
                "/platform/log/level"
        );

        serverManager.addEndpoint(
                "Endpoint for getting a list of all available health endpoints.",
                serverManager.listEndpointsHttpHandler,
                "/platform"
        );

        try {

            serverManager.addEndpoint(
                    "Endpoint for listing all the pipeline names available through side access.",
                    SideAccessApi.sideAccessPipelineNamesHttpHandler,
                    "/platform/side/access/pipeline/names"
            );

            serverManager.addEndpoint(
                    "Endpoint for executing a pipeline through side access.",
                    SideAccessApi.sideAccessReplayToPipelineHttpHandler,
                    "/platform/side/access/replay/to/pipeline"
            );

        } catch (Exception e) {
            log.warn("Failed to add side access endpoints.");
        }
    }

    public static void enableReadinessEndpoint() {
        readinessEndpointStatus = true;
    }

    public static void disableReadinessEndpoint() {
        readinessEndpointStatus = false;
    }
}