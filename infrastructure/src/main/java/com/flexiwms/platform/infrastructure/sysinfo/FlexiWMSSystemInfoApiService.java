package com.flexiwms.platform.infrastructure.sysinfo;


import com.flexiwms.platform.infrastructure.resources.http.HttpMethod;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.sun.net.httpserver.HttpHandler;
import io.netty.handler.codec.http.HttpResponseStatus;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.config.Configurator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

import static com.flexiwms.platform.infrastructure.sysinfo.SysInfoApiResponse.getSysInfoResponse;

public class FlexiWMSSystemInfoApiService {

    private FlexiWMSSystemInfoApiService() {}

    private static final Logger log = LogManager.getLogger(FlexiWMSSystemInfoApiService.class);

    public static final HttpHandler sysInfoHttpHandler = exchange -> {
        if (HttpMethod.GET.toString().equals(exchange.getRequestMethod())) {
            final var response = getSysInfoResponse(exchange.getRequestURI());
            var statusCode = HttpResponseStatus.OK.code();

            if (exchange.getRequestURI().getQuery() == null ||
                    exchange.getRequestURI().getQuery().split("=").length < 2) {
                statusCode = HttpResponseStatus.BAD_REQUEST.code();
            }

            exchange.sendResponseHeaders(statusCode, response.length());
            OutputStream output = exchange.getResponseBody();
            output.write(response.getBytes());
            output.flush();
        } else {
            exchange.sendResponseHeaders(HttpResponseStatus.METHOD_NOT_ALLOWED.code(), -1);
        }
        exchange.close();
    };

    public static final HttpHandler logLevelUpdateHttpHandler = exchange -> {
        if (HttpMethod.PUT.toString().equals(exchange.getRequestMethod())) {

            InputStream input = exchange.getRequestBody();
            StringBuilder stringBuilder = new StringBuilder();

            new BufferedReader(new InputStreamReader(input))
                    .lines()
                    .forEach(s -> stringBuilder.append(s));

            var data = JsonHelper.getInstance()
                    .deserializeFromString(UpdateLogLevelApiRequest.class, stringBuilder.toString());

            final var response = logLevelUpdate(data.getLoggerName(), data.getLogLevel());
            var statusCode = HttpResponseStatus.OK.code();

            if (exchange.getRequestURI() == null) {
                statusCode = HttpResponseStatus.BAD_REQUEST.code();
            }

            exchange.sendResponseHeaders(statusCode, response.length());
            OutputStream output = exchange.getResponseBody();
            output.write(response.getBytes());
            output.flush();

        } else {
            exchange.sendResponseHeaders(HttpResponseStatus.METHOD_NOT_ALLOWED.code(), -1);
        }
        exchange.close();
    };

    private static String logLevelUpdate(final String loggerName, final String logLevel) throws IOException {
        Level existingLevel = LogManager.getLogger(loggerName).getLevel();
        Configurator.setLevel(loggerName, Level.valueOf(logLevel));
        Level level = LogManager.getLogger(loggerName).getLevel();

        String response = "Log level for " + loggerName + " changed from " + existingLevel + " to " + level;
        log.info(response);
        return response;
    }
}
