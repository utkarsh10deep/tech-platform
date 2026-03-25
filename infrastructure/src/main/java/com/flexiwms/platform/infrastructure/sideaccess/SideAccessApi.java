package com.flexiwms.platform.infrastructure.sideaccess;

import com.flexiwms.platform.infrastructure.resources.http.HttpMethod;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.netty.handler.codec.http.HttpResponseStatus;

import java.io.OutputStream;

public abstract class SideAccessApi {

    private SideAccessApi() {}

    public static final HttpHandler sideAccessPipelineNamesHttpHandler = (HttpExchange exchange) -> {
        if (HttpMethod.GET.toString().equals(exchange.getRequestMethod())) {
            final var response = SideAccessRegistration.getAllRegisteredPipelines();
            var statusCode = HttpResponseStatus.OK.code();
            exchange.sendResponseHeaders(statusCode, response.length());
            OutputStream output = exchange.getResponseBody();
            output.write(response.getBytes());
            output.flush();
        } else {
            exchange.sendResponseHeaders(HttpResponseStatus.METHOD_NOT_ALLOWED.code(), -1);
        }
        exchange.close();
    };

    public static final HttpHandler sideAccessReplayToPipelineHttpHandler = (HttpExchange exchange) -> {
        if (HttpMethod.POST.toString().equals(exchange.getRequestMethod())) {

            var operation = new SideAccessOperation();

            var statusCode = HttpResponseStatus.OK.code();
            operation.tryGetData(exchange);

            if (operation.response == null) {
                operation.tryStartOperation();
                if (operation.response == null) {
                    operation.response = "SUCCESS";
                } else {
                    statusCode = HttpResponseStatus.INTERNAL_SERVER_ERROR.code();
                }
            } else {
                statusCode = HttpResponseStatus.BAD_REQUEST.code();
            }

            exchange.sendResponseHeaders(statusCode, operation.response.length());
            OutputStream output = exchange.getResponseBody();
            output.write(operation.response.getBytes());
            output.flush();

        } else {
            exchange.sendResponseHeaders(HttpResponseStatus.METHOD_NOT_ALLOWED.code(), -1);
        }

        exchange.close();
    };
}
