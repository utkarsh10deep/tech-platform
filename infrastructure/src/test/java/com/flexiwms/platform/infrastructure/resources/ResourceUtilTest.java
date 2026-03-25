package com.flexiwms.platform.infrastructure.resources;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceUtilTest {

    @Test
    void delimitedParameterToMap_emptyOrNull_returnsEmpty() {
        assertTrue(ResourceUtil.delimitedParameterToMap(";", "=", null).isEmpty());
        assertTrue(ResourceUtil.delimitedParameterToMap(";", "=", "").isEmpty());
    }

    @Test
    void delimitedParameterToMap_parsesPairs() {
        Map<String, String> m = ResourceUtil.delimitedParameterToMap(";", "=", "a=1;b=2");
        assertEquals("1", m.get("a"));
        assertEquals("2", m.get("b"));
    }

    @Test
    void extractParameters_httpQuery() {
        Map<String, String> m = ResourceUtil.extractParameters("http://host/path?foo=bar&x=1");
        assertEquals("bar", m.get("foo"));
        assertEquals("1", m.get("x"));
    }

    @Test
    void extractParameters_customScheme() {
        Map<String, String> m = ResourceUtil.extractParameters("kafka://topic?group=mygroup");
        assertEquals("mygroup", m.get("group"));
    }

    @Test
    void extractParameters_caseInsensitiveKeys() {
        Map<String, String> m = ResourceUtil.extractParameters(
                "http://h?Name=Val", Set.of("name"));
        assertEquals("Val", m.get("name"));
    }

    @Test
    void rebuildUriQuery_appendsQueryString() {
        String out = ResourceUtil.rebuildUriQuery("http://x/y?old=1", Map.of("a", "b"));
        assertTrue(out.contains("a=b"));
    }

    @Test
    void buildUri_encodesQuery() throws URISyntaxException {
        URI uri = ResourceUtil.buildUri("https", "example.com", Map.of("q", "v"));
        assertEquals("https", uri.getScheme());
        assertEquals("example.com", uri.getHost());
        assertEquals("q=v", uri.getQuery());
    }

    @Test
    void buildUri_emptyParams_noQuery() throws URISyntaxException {
        URI uri = ResourceUtil.buildUri("http", "localhost", Map.of());
        assertNull(uri.getQuery());
    }

    @Test
    void tryParseInteger_validAndInvalid() {
        assertEquals(Optional.of(7), ResourceUtil.tryParseInteger("7"));
        assertFalse(ResourceUtil.tryParseInteger("x").isPresent());
    }

    @Test
    void parse_returnsParsedResourceDefinition() {
        ResourceUtil.ParsedResourceDefinition p = ResourceUtil.parse("http://h?k=1&flag=true");
        assertEquals(Optional.of("1"), p.getString("k"));
        assertEquals(Optional.of(true), p.getBoolean("flag"));
        assertEquals(1, p.getIntegerOrDefault("k", 0));
        assertEquals(99, p.getIntegerOrDefault("missing", 99));
        assertEquals(1L, p.getLongOrDefault("k", 0L));
        assertEquals(1.5, p.getDoubleOrDefault("d", 1.5), 0.001);
    }

    @Test
    void extractParametersRetainingCaseForGivenPrefix() {
        Map<String, String> m = ResourceUtil.extractParametersRetainingCaseForGivenPrefix(
                "http://h?PrefixedKey=1&other=2",
                Set.of("Prefixed"));
        assertEquals("1", m.get("PrefixedKey"));
        assertEquals("2", m.get("other"));
    }
}
