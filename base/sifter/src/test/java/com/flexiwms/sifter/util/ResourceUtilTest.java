package com.flexiwms.sifter.util;

import org.apache.http.client.utils.URIBuilder;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

import static org.apache.http.client.utils.URLEncodedUtils.parse;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceUtilTest {

    @Test
    void appendSelectorToResourceURI_addsSelectorAndPreservesQueryParams() throws URISyntaxException {
        URI updated = ResourceUtil.appendSelectorToResourceURI(
                "kafka://localhost?topic=orders&selector=existing",
                "(a==1)"
        );

        Map<String, String> queryParams = parse(updated, StandardCharsets.UTF_8)
                .stream()
                .collect(Collectors.toMap(p -> p.getName(), p -> p.getValue(), (a, b) -> b));

        assertEquals("orders", queryParams.get("topic"));
        assertEquals("(a==1)-and-existing", queryParams.get("selector"));
    }

    @Test
    void formatSelectorString_handlesBlankAndNonBlank() {
        assertEquals("(x==1)", ResourceUtil.formatSelectorString("x==1"));
        assertEquals(null, ResourceUtil.formatSelectorString(" "));
    }

    @Test
    void splitCompositeResource_splitsByCaret() {
        assertArrayEquals(
                new String[]{"a", "b", "c"},
                ResourceUtil.splitCompositeResource("a^b^c")
        );
    }

    @Test
    void appendQueryParamIfNotBlank_onlyAddsWhenPresent() throws URISyntaxException {
        var builder = new URIBuilder("kafka://localhost?topic=orders");
        ResourceUtil.appendQueryParamIfNotBlank(builder, "consumerGroup", "");
        ResourceUtil.appendQueryParamIfNotBlank(builder, "rewindOffsetsByMinutes", "10");

        String query = builder.build().getQuery();
        assertTrue(query.contains("topic=orders"));
        assertTrue(query.contains("rewindOffsetsByMinutes=10"));
    }
}
