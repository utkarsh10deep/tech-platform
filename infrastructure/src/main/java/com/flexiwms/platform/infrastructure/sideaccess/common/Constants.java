package com.flexiwms.platform.infrastructure.sideaccess.common;

public class Constants {

    private Constants() {
        throw new IllegalArgumentException("No instance of this class is allowed, all properties are static.");
    }

    public static final String PLATFORM_HTTP_REPLAY_HEADER_NUMBER = "platformdeadletterreplaymessagenumber";
    public static final String SESSION_ID_HEADER_KEY = "platformdeadletterreplaysessionid";
    public static final String PLATFORM_HTTP_REPLAY_HEADER_KEYS = "platform-metadata-keys";
    public static final String PLATFORM_HTTP_REPLAY_HEADER_VALUES = "platform-metadata-values";
}
