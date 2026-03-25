package com.flexiwms.platform.infrastructure.utils;

import java.util.List;

public interface PlatformJson {

    <T> byte[] serializeToBytes(T t);

    <T> String serializeToString(T t);

    <T> T deserializeFromBytes(Class<T> manifest, byte[] bytes);

    <T> T deserializeFromString(Class<T> manifest, String jsonString);

    <T> T deserializeFromResource(Class<T> manifest, String resource);

    <T> List<T> deserializeAsList(Class<T> manifest, byte[] bytes);

    <T> List<T> deserializeAsList(Class<T> manifest, String jsonString);
}
