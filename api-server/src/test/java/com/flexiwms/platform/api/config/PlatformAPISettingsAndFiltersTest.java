package com.flexiwms.platform.api.config;

import com.flexiwms.platform.api.filters.FilterPriorities;
import com.flexiwms.platform.api.tracing.APIHeaders;
import org.junit.jupiter.api.Test;

import javax.ws.rs.core.MultivaluedHashMap;
import javax.ws.rs.core.MultivaluedMap;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformAPISettingsAndFiltersTest {

    @Test
    void platformAPISettings_defaultBypassPaths_includeHealthAndSwagger() {
        List<String> paths = PlatformAPISettings.getInstance().getBypassPaths();
        assertTrue(paths.contains("/platform/health"));
        assertTrue(paths.contains("/swagger"));
    }

    @Test
    void platformAPISettings_filteredHeaders_respectsPredicate() {
        PlatformAPISettings s = PlatformAPISettings.getInstance();
        s.setTraceableHeaders(Predicate.isEqual("X-Trace"));
        MultivaluedMap<String, String> headers = new MultivaluedHashMap<>();
        headers.putSingle("X-Trace", "a");
        headers.putSingle("Other", "b");
        assertEquals("a", s.assignTraceableHeaderFilter(headers).get("X-Trace"));
        assertFalse(s.assignTraceableHeaderFilter(headers).containsKey("Other"));
    }

    @Test
    void platformAPISettings_nullFilter_returnsEmptyMap() {
        PlatformAPISettings s = PlatformAPISettings.getInstance();
        s.setTraceableHeaders(null);
        MultivaluedMap<String, String> headers = new MultivaluedHashMap<>();
        headers.putSingle("K", "v");
        assertTrue(s.assignTraceableHeaderFilter(headers).isEmpty());
    }

    @Test
    void apiHeaders_traceId_prefersW3CHeader() {
        MultivaluedMap<String, String> headers = new MultivaluedHashMap<>();
        headers.putSingle("trace-id", "tid-123");
        APIHeaders apiHeaders = new APIHeaders();
        assertEquals("tid-123", apiHeaders.getTraceId(headers));
    }

    @Test
    void apiHeaders_createTraceInfo_combinesIds() {
        MultivaluedMap<String, String> headers = new MultivaluedHashMap<>();
        headers.putSingle("trace-id", "t");
        headers.putSingle("span-id", "s");
        headers.putSingle("parent-id", "p");
        APIHeaders apiHeaders = new APIHeaders();
        var info = apiHeaders.createTraceInfo(headers);
        assertEquals("t", info.getTraceId());
        assertEquals("s", info.getSpanId());
        assertEquals("p", info.getParentId());
    }

    @Test
    void apiHeaders_createOperationInfo_readsOperationHeaders() {
        MultivaluedMap<String, String> headers = new MultivaluedHashMap<>();
        headers.putSingle("operationName", "op");
        headers.putSingle("hostName", "h");
        headers.putSingle("producerName", "prod");
        APIHeaders apiHeaders = new APIHeaders();
        var op = apiHeaders.createOperationInfo(headers);
        assertEquals("op", op.getOperationName());
        assertEquals("h", op.getHostName());
        assertEquals("prod", op.getProducerName());
        assertNotNull(op.getTimestamp());
    }

    @Test
    void filterPriorities_ordering() {
        assertTrue(FilterPriorities.BYPASS < FilterPriorities.ENTRY_AND_EXIT);
        assertTrue(FilterPriorities.ENTRY_AND_EXIT < FilterPriorities.PRE_AUTHENTICATION);
    }
}
