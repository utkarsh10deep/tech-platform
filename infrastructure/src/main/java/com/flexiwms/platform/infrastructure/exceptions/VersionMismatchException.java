package com.flexiwms.platform.infrastructure.exceptions;

public class VersionMismatchException extends NonTransientException {

    private final static String DEFAULT_MESSAGE = "Version mismatch detected";

    private final String expectedVersion;
    private final String providedVersion;

    public VersionMismatchException() {
        this(DEFAULT_MESSAGE, (Throwable) null);
    }

    public VersionMismatchException(final String expectedVersion,
                                    final String providedVersion) {
        this(expectedVersion, providedVersion, DEFAULT_MESSAGE, null);
    }

    public VersionMismatchException(final Throwable cause) {
        this(DEFAULT_MESSAGE, cause);
    }

    public VersionMismatchException(final String message,
                                    final Throwable cause) {
        this(null, null, message, cause);
    }

    public VersionMismatchException(final String expectedVersion,
                                    final String providedVersion,
                                    final String message,
                                    final Throwable cause) {
        super(message, cause);
        this.expectedVersion = expectedVersion;
        this.providedVersion = providedVersion;
    }

    public String getExpectedVersion() {
        return expectedVersion;
    }

    public String getProvidedVersion() {
        return providedVersion;
    }
}
