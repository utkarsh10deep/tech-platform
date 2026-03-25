package com.flexiwms.platform.infrastructure.utils;

import java.util.UUID;

public final class UUIDUtil {

    private UUIDUtil() {
    }

    public static String newUUIDWithoutDashes() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static int hashFromNewUUID(final int mod) {
        return HashingUtil.hashFromUUID(newUUIDWithoutDashes(), mod);
    }
}
