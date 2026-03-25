package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JacksonHelperTest {

    private JacksonHelper helper;

    @BeforeEach
    void setUp() {
        helper = new JacksonHelper();
    }

    @Test
    void serializeToBytes_roundTrip() {
        record Sample(String name, int x) {}
        Sample h = new Sample("a", 1);
        byte[] bytes = helper.serializeToBytes(h);
        Sample out = helper.deserializeFromBytes(Sample.class, bytes);
        assertEquals(h.name(), out.name());
        assertEquals(h.x(), out.x());
    }

    @Test
    void serializeToString_deserializeFromString() {
        Map<String, Object> map = Map.of("k", "v");
        String json = helper.serializeToString(map);
        assertTrue(json.contains("k"));
        @SuppressWarnings("unchecked")
        Map<String, Object> back = helper.deserializeFromString(Map.class, json);
        assertEquals("v", back.get("k"));
    }

    @Test
    void deserializeAsList_fromBytes() {
        String json = "[{\"value\":\"a\"},{\"value\":\"b\"}]";
        List<Holder> list = helper.deserializeAsList(Holder.class, json.getBytes());
        assertEquals(2, list.size());
        assertEquals("a", list.get(0).value);
        assertEquals("b", list.get(1).value);
    }

    @Test
    void deserializeAsList_fromString() {
        List<Holder> list = helper.deserializeAsList(Holder.class, "[{\"value\":\"z\"}]");
        assertEquals(1, list.size());
        assertEquals("z", list.get(0).value);
    }

    @Test
    void deserializeFromResource_loadsClasspathFile() {
        Holder h = helper.deserializeFromResource(Holder.class, "sample-helper.json");
        assertEquals("from-resource", h.value);
    }

    @Test
    void deserializeFromResource_missingResource_throws() {
        assertThrows(IllegalArgumentException.class, () ->
                helper.deserializeFromResource(Holder.class, "does-not-exist-12345.json"));
    }

    @Test
    void deserializeFromBytes_invalidJson_throws() {
        assertThrows(UncheckedIOException.class, () ->
                helper.deserializeFromBytes(Holder.class, "{".getBytes()));
    }

    static class Holder {
        public String value;
    }
}
