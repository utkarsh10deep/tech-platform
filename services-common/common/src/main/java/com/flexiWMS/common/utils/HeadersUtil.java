package com.flexiwms.common.utils;

import javax.ws.rs.core.HttpHeaders;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public class HeadersUtil {

    private static final Predicate<String> headerKeyFilter =
            Arrays.asList(Constants.WMSStandardHeaders)::contains;

    private HeadersUtil() {
    }

    public static Map<String, Object> getStandardHeaders(HttpHeaders requestHeaders) {
        Map<String, Object> headers = new HashMap<>();
        requestHeaders.getRequestHeaders().entrySet().stream()
                .filter(entry -> headerKeyFilter.test(entry.getKey()))
                .forEach(entry ->
                        ((List<?>) entry.getValue()).stream().findFirst().ifPresent(val ->
                                headers.put(entry.getKey(), val)
                        )
                );
        return headers;
    }
}
