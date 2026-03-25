package com.flexiwms.platform.infrastructure.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class HashingUtil {

    private HashingUtil() {
    }

    public static int hashFromUUID(final String uuid, final int mod) {
        if (mod <= 0) {
            return 0;
        }
        return Math.floorMod(uuid == null ? 0 : uuid.hashCode(), mod);
    }

    public static String computeHashFixedLength(final String input, final int hashLength) {
        if (hashLength <= 0) {
            return "";
        }
        try {
            final MessageDigest md = MessageDigest.getInstance("SHA-256");
            final byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            final StringBuilder sb = new StringBuilder();
            for (final byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            final String hex = sb.toString();
            return hex.substring(0, Math.min(hashLength, hex.length()));
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
