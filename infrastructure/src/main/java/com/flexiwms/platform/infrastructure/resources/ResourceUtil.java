package com.flexiwms.platform.infrastructure.resources;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

public final class ResourceUtil {
    private static final String PARAM_SEPARATOR = "&";
    private static final String KEY_VALUE_SEPARATOR = "=";
    private static final String HTTP = "http";
    private static final String HTTPS = "https";
    private static final String ENCODED_NULL = "-null-";

    private ResourceUtil() {
        throw new IllegalStateException("Utility class");
    }

    public static Map<String,String> delimitedParameterToMap(String rowDelimiter, String pairDelimiter, String rawInput) {
        if(Objects.isNull(rawInput) || rawInput.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String,String> map = new HashMap<>();
        for(String param : rawInput.split(rowDelimiter)) {
            String[] keyValue = param.split(pairDelimiter, 2);
            String key = keyValue[0].trim();
            String value = keyValue[1].trim();
            map.put(key, value);
        }
        return map;
    }

    private static String removeCustomScheme(String uri) {
        String scheme = URI.create(uri).getScheme();
        if(HTTP.equalsIgnoreCase(scheme) || HTTPS.equalsIgnoreCase(scheme)) {
            return uri;
        } else {
            return uri.substring(scheme.length() + 1); // Remove scheme and the following ':'
        }
    }

    private static String decode(final String value) {
        try {
            final var decoded = URLDecoder.decode(value, StandardCharsets.UTF_8.name());
            return ENCODED_NULL.equals(decoded) ? null : decoded;
        } catch (final UnsupportedEncodingException e) {
            return value; // Fallback to original value if decoding fails
        }
    }

    public static Map<String,String> toHashMap(String rowDelimiter, String pairDelimiter, String rawInput, Set<String> caseInsensitiveFields) {
        Map<String,String> map = new HashMap<>();
        if(Objects.isNull(rawInput) || rawInput.isEmpty()) {
            return map;
        }
        String uri = removeCustomScheme(rawInput);
        String allUriParams = URI.create(uri).getRawQuery();
        String regex = "(?![^\\[]*])" + Pattern.quote(rowDelimiter); // Split on rowDelimiter but ignore it if it's inside square brackets
        if(allUriParams != null) {
            for(String param: allUriParams.split(regex)) {
                String [] keyValuepair = param.split(KEY_VALUE_SEPARATOR, 2);
                Optional.ofNullable(caseInsensitiveFields)
                        .ifPresentOrElse(
                                params -> map.put(getKey(params, keyValuepair), decode(keyValuepair[1])),
                                () -> map.put(decode(keyValuepair[0]), decode(keyValuepair[1]))
                        );
            }
        }
        return map;
    }

    public static Map<String,String> toHashMapWithCaseSensitivePrefix(String rowDelimiter, String pairDelimiter, String rawInput, Set<String> prefixCaseSensitiveList) {
        Map<String,String> map = new HashMap<>();
        if(Objects.isNull(rawInput) || rawInput.isEmpty()) {
            return map;
        }
        String uri = removeCustomScheme(rawInput);
        String allUriParams = URI.create(uri).getRawQuery();
        String regex = "(?![^\\[]*])" + Pattern.quote(rowDelimiter); // Split on rowDelimiter but ignore it if it's inside square brackets
        if(allUriParams != null) {
            for(String param: allUriParams.split(regex)) {
                String [] keyValuepair = param.split(pairDelimiter, 2);
                if(prefixCaseSensitiveList.stream().anyMatch(x -> keyValuepair[0].startsWith(x))) {
                    map.put(keyValuepair[0], decode(keyValuepair[1]));
                } else {
                    map.put(decode(keyValuepair[0].toLowerCase()), decode(keyValuepair[1]));
                }
            }
        }
        return map;
    }

    private static String getKey(Set<String> caseInsensitiveFields, String[] keyValuePair) {
        return caseInsensitiveFields.contains(keyValuePair[0].toLowerCase()) ? keyValuePair[0].toLowerCase() : keyValuePair[0];
    }
    public static Map<String,String> extractParameters(String uri) {
        return toHashMap(PARAM_SEPARATOR, KEY_VALUE_SEPARATOR, uri, null);
    }
    public static Map<String,String> extractParameters(String uri, Set<String> caseInsensitiveFields) {
        return toHashMap(PARAM_SEPARATOR, KEY_VALUE_SEPARATOR, uri, caseInsensitiveFields);
    }
    public static Map<String,String> extractParametersRetainingCaseForGivenPrefix(String uri, Set<String> prefixCaseSensitive) {
        return toHashMapWithCaseSensitivePrefix(PARAM_SEPARATOR, KEY_VALUE_SEPARATOR, uri, prefixCaseSensitive);
    }

    public static String rebuildUriQuery(String originalUri, Map<String,String> parameters) {
        String base = removeCustomScheme(originalUri).split("\\?",2)[0];
        StringBuilder query = new StringBuilder();
        if(!parameters.isEmpty()) {
            for(Map.Entry<String,String> entry: parameters.entrySet()) {
                String separator = query.toString().isEmpty() ? "?" : "&";
                String param = separator + entry.getKey() + "=" + entry.getValue();
                query.append(param);
            }
        }
        return base + query;
    }

    public static URI buildUri(String scheme, String host, Map<String,String> parameters) throws URISyntaxException {
        StringBuilder query = new StringBuilder();
        for (Map.Entry<String, String> entry : parameters.entrySet()) {
            if (query.length() > 0) {
                query.append('&');
            }
            query.append(entry.getKey()).append('=').append(entry.getValue());
        }
        String q = query.length() == 0 ? null : query.toString();
        return new URI(scheme, null, host, -1, null, q, null);
    }

    /**
     * Parses a resource URI into query parameters (same rules as {@link ParsedResourceDefinition}).
     */
    public static ParsedResourceDefinition parse(final String resourceUri) {
        return new ParsedResourceDefinition(resourceUri);
    }

    public static Optional<Integer> tryParseInteger(String value) {
        try {
            return Optional.of(Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static class ParsedResourceDefinition {
        private final Map<String,String> parameters;

        private ParsedResourceDefinition(final String resourceUri) {
            this.parameters = ResourceUtil.extractParameters(resourceUri);
        }

        public Optional<String> getString(String key) {
            return Optional.ofNullable(parameters.get(key.toLowerCase()));
        }

        public String getStringOrDefault(String key, String defaultValue) {
            return parameters.getOrDefault(key.toLowerCase(), defaultValue);
        }

        public Optional<Boolean> getBoolean(final String key) {
            return getString(key).map(Boolean::parseBoolean);
        }

        public boolean getBooleanOrDefault(final String key, final boolean defaultValue) {
            return getString(key).map(Boolean::parseBoolean).orElse(defaultValue);
        }

        public Optional<Integer> getInteger(final String key) {
            return getString(key).flatMap(ResourceUtil::tryParseInteger);
        }

        public int getIntegerOrDefault(final String key, final int defaultValue) {
            return getString(key).flatMap(ResourceUtil::tryParseInteger).orElse(defaultValue);
        }

        public Optional<Long> getLong(final String key) {
            return getString(key).flatMap(value -> {
                try {
                    return Optional.of(Long.parseLong(value));
                } catch (NumberFormatException e) {
                    return Optional.empty();
                }
            });
        }

        public long getLongOrDefault(final String key, final long defaultValue) {
            return getString(key).flatMap(value -> {
                try {
                    return Optional.of(Long.parseLong(value));
                } catch (NumberFormatException e) {
                    return Optional.empty();
                }
            }).orElse(defaultValue);
        }
        public Optional<Double> getDouble(final String key) {
            return getString(key).flatMap(value -> {
                try {
                    return Optional.of(Double.parseDouble(value));
                } catch (NumberFormatException e) {
                    return Optional.empty();
                }
            });
        }
        public double getDoubleOrDefault(final String key, final double defaultValue) {
            return getString(key).flatMap(value -> {
                try {
                    return Optional.of(Double.parseDouble(value));
                } catch (NumberFormatException e) {
                    return Optional.empty();
                }
            }).orElse(defaultValue);
        }
    }

}
