package com.flexiwms.core.adapters;

import java.util.HashMap;
import java.util.Map;

public class IdentityJsonDataAdapter extends JsonDataAdapter {

    private static final Map<Class<?>, Class<?>> identityMap;
    private static final IdentityJsonDataAdapter instance;

    static {
        identityMap = new HashMap<>();
        // identity mapping: key -> same class
        identityMap.putAll(new HashMap<Class<?>, Class<?>>() {
            @Override
            public Class<?> get(Object key) {
                return (Class<?>) key;
            }
        });

        instance = new IdentityJsonDataAdapter();
    }

    private IdentityJsonDataAdapter() {
        super(identityMap);
    }

    public static IdentityJsonDataAdapter getInstance() {
        return instance;
    }
}
