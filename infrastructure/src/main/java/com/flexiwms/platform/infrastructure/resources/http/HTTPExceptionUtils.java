package com.flexiwms.platform.infrastructure.resources.http;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.exceptions.TransientException;
import io.netty.handler.codec.http.HttpResponseStatus;
import okhttp3.Response;

import java.io.InterruptedIOException;
import java.util.Set;

public class HTTPExceptionUtils {

    private static final Set<Integer> standardTransientErrorCodesSet;
    private static final Set<Integer> customTransientErrorCodes;

    public static final int HTTP_UNKNOWN_ERROR_CODE = 520;
    public static final int HTTP_UNKNOWN_WEB_SERVER_ERROR_CODE = 521;

    public static final String HTTP_UNKNOWN_ERROR_REASON_PHRASE = "Unknown Error";
    public static final String HTTP_UNKNOWN_WEB_SERVER_ERROR_REASON_PHRASE = "Unknown Web Server Error";

    private HTTPExceptionUtils() {
        throw new IllegalStateException("Utility class");
    }

    static {
        standardTransientErrorCodesSet = Set.of(
                HttpResponseStatus.REQUEST_TIMEOUT.code(),
                HttpResponseStatus.CONFLICT.code(),
                HttpResponseStatus.REQUEST_ENTITY_TOO_LARGE.code(),
                HttpResponseStatus.LOCKED.code(),
                HttpResponseStatus.UNORDERED_COLLECTION.code(),
                HttpResponseStatus.TOO_MANY_REQUESTS.code(),
                HttpResponseStatus.INTERNAL_SERVER_ERROR.code(),
                HttpResponseStatus.BAD_GATEWAY.code(),
                HttpResponseStatus.SERVICE_UNAVAILABLE.code(),
                HttpResponseStatus.GATEWAY_TIMEOUT.code(),
                HttpResponseStatus.UNPROCESSABLE_ENTITY.code()
        );

        customTransientErrorCodes = Set.of(
                ExtendedHttpResponseStatus.HTTP_UNKNOWN_ERROR.code(),
                ExtendedHttpResponseStatus.HTTP_UNKNOWN_WEB_SERVER_ERROR.code()
        );
    }

    private static class ExtendedHttpResponseStatus extends HttpResponseStatus {

        private static final ExtendedHttpResponseStatus HTTP_UNKNOWN_ERROR =
                new ExtendedHttpResponseStatus(
                        HTTP_UNKNOWN_ERROR_CODE,
                        HTTP_UNKNOWN_ERROR_REASON_PHRASE
                );

        private static final ExtendedHttpResponseStatus HTTP_UNKNOWN_WEB_SERVER_ERROR =
                new ExtendedHttpResponseStatus(
                        HTTP_UNKNOWN_WEB_SERVER_ERROR_CODE,
                        HTTP_UNKNOWN_WEB_SERVER_ERROR_REASON_PHRASE
                );

        private ExtendedHttpResponseStatus(int code, String reasonPhrase) {
            super(code, reasonPhrase);
        }

        private static HttpResponseStatus value(int code) {
            switch (code) {
                case 520:
                    return HTTP_UNKNOWN_ERROR;
                case 521:
                    return HTTP_UNKNOWN_WEB_SERVER_ERROR;
                default:
                    throw new IllegalArgumentException("Unknown status code: " + code);
            }
        }
    }

    public static RuntimeException getException(final Response response,
                                                final String identifier,
                                                final byte[] responseBody) {

        var errorCode = response.code();

        if (standardTransientErrorCodesSet.contains(errorCode)) {
            return transientException(
                    HttpResponseStatus.valueOf(errorCode).reasonPhrase(),
                    identifier,
                    response
            );
        } else if (customTransientErrorCodes.contains(errorCode)) {
            return transientException(
                    ExtendedHttpResponseStatus.value(errorCode).reasonPhrase(),
                    identifier,
                    response
            );
        } else {
            return nonTransientException(
                    HttpResponseStatus.valueOf(errorCode).reasonPhrase(),
                    identifier,
                    response,
                    responseBody
            );
        }
    }

    public static RuntimeException getException(final Throwable exception,
                                                final String identifier) {

        if (exception instanceof InterruptedIOException) {
            return new TransientException(exception);
        } else {
            return nonTransientException(
                    "Http operation could not be completed.",
                    identifier,
                    exception
            );
        }
    }

    private static TransientException transientException(final String reason,
                                                         final String identifier,
                                                         final Response response) {

        var message = formatMessage(String.valueOf(response.code()), identifier, reason);
        return new TransientException(message);
    }

    private static NonTransientException nonTransientException(final String reason,
                                                               final String identifier,
                                                               final Response response,
                                                               final byte[] responseBody) {

        var message = formatMessage(String.valueOf(response.code()), identifier, reason);
        return new NonTransientException(message, responseBody);
    }

    private static NonTransientException nonTransientException(final String reason,
                                                               final String identifier,
                                                               final Throwable exception) {

        var message = formatMessage(exception.getMessage(), identifier, reason);
        return new NonTransientException(message, exception);
    }

    private static String formatMessage(String code,
                                        String identifier,
                                        String message) {

        return String.format(
                "HTTP Exception code=%s identifier=%s | %s",
                code,
                identifier,
                message
        );
    }
}
