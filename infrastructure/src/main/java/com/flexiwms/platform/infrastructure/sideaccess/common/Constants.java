package com.flexiwms.platform.infrastructure.sideaccess.common;

public class Constants {

    private Constants() {
        throw new IllegalArgumentException("No instance of this class is allowed, all properties are static.");
    }

    public static final String QUIVER_HTTP_REPLAY_HEADER_NUMBER = "quiverdeadletterreplaymessagenumber";
    public static final String SESSION_ID_HEADER_KEY = "quiverdeadletterreplaysessionid";
    public static final String QUIVER_HTTP_REPLAY_HEADER_KEYS = "quiver-metadata-keys";
    public static final String QUIVER_HTTP_REPLAY_HEADER_VALUES = "quiver-metadata-values";
}
