package com.flexiwms.platform.api;

public class AppConstants {

    private AppConstants() {
        throw new UnsupportedOperationException("Static member utility class, can't be instantiated");
    }

    public static final String CONTENT_TYPE = "Content-Type";

    public static final String APPLICATION_JSON = "application/json";

    public static final int GENERIC_APP_ERROR_CODE = 5001;

    public static final String FLEXIWMS_API_URI = "flexiwms-api-uri";
}
