package com.flexiwms.platform.api.errorhandling;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.StringJoiner;

public class ErrorResponse {

    @JsonProperty
    int code;

    @JsonProperty
    String message;

    private ErrorResponse() {
    }

    private ErrorResponse(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public static ErrorResponseBuilder builder() {
        return new ErrorResponseBuilder();
    }

    @Override
    public String toString() {
        return new StringJoiner(", ", ErrorResponse.class.getSimpleName() + "[", "]")
                .add("code=" + code)
                .add("message='" + message + "'")
                .toString();
    }

    public static final class ErrorResponseBuilder {
        int code;
        String message;

        private ErrorResponseBuilder() {
        }

        public ErrorResponseBuilder code(int code) {
            this.code = code;
            return this;
        }

        public ErrorResponseBuilder message(String message) {
            this.message = message;
            return this;
        }

        public ErrorResponse build() {
            return new ErrorResponse(code, message);
        }
    }
}
