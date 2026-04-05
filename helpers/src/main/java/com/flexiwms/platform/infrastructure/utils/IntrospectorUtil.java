package com.flexiwms.platform.infrastructure.utils;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public final class IntrospectorUtil {

    private IntrospectorUtil() {
    }

    public static Map<String, Object> pojoToMap(Object bean) {
        if (bean == null) {
            return Map.of();
        }
        try {
            Map<String, Object> map = new HashMap<>();
            for (PropertyDescriptor pd : Introspector.getBeanInfo(bean.getClass(), Object.class).getPropertyDescriptors()) {
                Method reader = pd.getReadMethod();
                if (reader != null) {
                    map.put(pd.getName(), reader.invoke(bean));
                }
            }
            return map;
        } catch (IntrospectionException | InvocationTargetException | IllegalAccessException e) {
            throw new IllegalStateException("Failed to convert bean to map", e);
        }
    }
}
