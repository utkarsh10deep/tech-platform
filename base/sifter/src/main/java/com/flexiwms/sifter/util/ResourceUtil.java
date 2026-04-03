package com.flexiwms.sifter.util;

import org.apache.commons.lang3.StringUtils;
import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.client.utils.URLEncodedUtils;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ResourceUtil {

    private ResourceUtil() {
    }

    private static final String SELECTOR = "selector";

    /**
     * Constructs a new URI by appending the selector condition to the given source configuration URI.
     *
     * @param uri             The original source configuration URI.
     * @param selectorString  The selector condition to append.
     * @return The updated URI with the selector condition applied.
     * @throws URISyntaxException If the URI syntax is invalid during processing.
     */
    public static URI appendSelectorToResourceURI(String uri, String selectorString) throws URISyntaxException {
        String baseUri = StringUtils.substringBefore(uri, "?");
        String query = StringUtils.substringAfter(uri, "?");

        // Build selector by appending existing selector values if present
        String selector = URLEncodedUtils.parse(query, StandardCharsets.UTF_8)
                .stream()
                .filter(param -> SELECTOR.equals(param.getName()))
                .findAny()
                .map(pair -> selectorString + "-and-" + pair.getValue())
                .orElse(selectorString);

        // Parse query parameters and construct new URI with the updated selector
        List<NameValuePair> nameValuePairs = URLEncodedUtils.parse(query, StandardCharsets.UTF_8);
        final var encodedBaseUri = URLEncoder.encode(baseUri, StandardCharsets.UTF_8);
        return new URIBuilder(encodedBaseUri)
                .addParameters(nameValuePairs)
                .setParameter(SELECTOR, selector)
                .build();
    }

    /**
     * This method takes a selector string and formats it to include parentheses.
     * If the selector is blank, it returns null.
     *
     * @param selector The selector string to be formatted.
     * @return The formatted selector string or null if the selector is blank.
     */
    public static String formatSelectorString(String selector) {
        return StringUtils.isNotBlank(selector) ? "(" + selector + ")" : null;
    }

    /**
     * Splits a composite resource string into an array of individual resource strings.
     *
     * @param source The composite resource string to split.
     * @return An array of individual resource strings.
     */
    public static String[] splitCompositeResource(String source) {
        return source.split("\\^");
    }

    /**
     * Appends a query parameter to the given URI builder if the value is not blank.
     *
     * @param uriBuilder The URI builder to append the query parameter to.
     * @param paramName  The name of the query parameter.
     * @param paramValue The value of the query parameter.
     */
    public static void appendQueryParamIfNotBlank(URIBuilder uriBuilder, String paramName, String paramValue) {
        if (StringUtils.isNotBlank(paramValue)) {
            uriBuilder.setParameter(paramName, paramValue);
        }
    }
}
