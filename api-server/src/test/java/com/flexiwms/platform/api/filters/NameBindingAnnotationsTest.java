package com.flexiwms.platform.api.filters;

import com.flexiwms.platform.api.filters.authorization.Authorizer;
import org.junit.jupiter.api.Test;

import java.lang.annotation.RetentionPolicy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NameBindingAnnotationsTest {

    @Test
    void requestFilter_runtimeRetention() {
        assertEquals(RetentionPolicy.RUNTIME, RequestFilter.class.getAnnotation(java.lang.annotation.Retention.class).value());
    }

    @Test
    void responseFilter_runtimeRetention() {
        assertEquals(RetentionPolicy.RUNTIME, ResponseFilter.class.getAnnotation(java.lang.annotation.Retention.class).value());
    }

    @Test
    void authorizer_runtimeRetention() {
        assertEquals(RetentionPolicy.RUNTIME, Authorizer.class.getAnnotation(java.lang.annotation.Retention.class).value());
    }
}
