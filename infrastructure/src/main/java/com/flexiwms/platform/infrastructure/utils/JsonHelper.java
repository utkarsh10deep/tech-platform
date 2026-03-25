package com.flexiwms.platform.infrastructure.utils;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public final class JsonHelper {

    private static final JsonHelper instance = new JsonHelper();

    private final PlatformJson platformJson;

    private JsonHelper() {
        platformJson = new JacksonHelper();
    }

    public static JsonHelper getInstance() {
        return instance;
    }

    public <T> byte[] serializeToBytes(final T t) {
        return platformJson.serializeToBytes(t);
    }

    public <T> String serializeToString(final T t) {
        return platformJson.serializeToString(t);
    }

    public <T> T deserializeFromBytes(final Class<T> manifest, final byte[] bytes) {
        return platformJson.deserializeFromBytes(manifest, bytes);
    }

    public <T> T deserializeFromString(final Class<T> manifest, final String jsonString) {
        return platformJson.deserializeFromString(manifest, jsonString);
    }

    public <T> T deserializeFromResource(final Class<T> manifest, final String resource) {
        return platformJson.deserializeFromResource(manifest, resource);
    }

    public <T> List<T> deserializeAsList(Class<T> manifest, final byte[] bytes) {
        return platformJson.deserializeAsList(manifest, bytes);
    }

    public <T> List<T> deserializeAsList(Class<T> manifest, final String jsonString) {
        return platformJson.deserializeAsList(manifest, jsonString);
    }

    public <T> T[] truncateBySize(final T[] array, final int maxSizeInBytes) {
        int sizeSoFarInBytes = 0;
        int numberOfElements = 0;

        for (T element : array) {
            int sizeInBytesForElement =
                    element.toString().getBytes(StandardCharsets.UTF_16).length;

            if (sizeInBytesForElement + sizeSoFarInBytes <= maxSizeInBytes) {
                numberOfElements++;
                sizeSoFarInBytes += sizeInBytesForElement;
            }
        }

        return numberOfElements == array.length
                ? array
                : Arrays.copyOf(array, numberOfElements);
    }
}
