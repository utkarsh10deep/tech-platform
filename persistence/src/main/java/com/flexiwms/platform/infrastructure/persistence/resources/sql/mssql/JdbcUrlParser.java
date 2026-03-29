package com.flexiwms.platform.infrastructure.persistence.resources.sql.mssql;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public class JdbcUrlParser {

    public static final String HOST = "host";
    public static final String PORT = "port";

    private JdbcUrlParser() {
        throw new UnsupportedOperationException("Util class!");
    }

    public static Map<String, String> parse(String jdbcUrl) throws URISyntaxException {

        String urlWithoutJdbc = jdbcUrl.substring(5);
        String[] urlParts = urlWithoutJdbc.split(";");

        URI uri = new URI(urlParts[0]);
        String host = uri.getHost();
        int port = uri.getPort();

        final var properties = Arrays.stream(urlParts)
                .map(s -> s.split("="))
                .filter(parts -> parts.length > 1)
                .collect(Collectors.toMap(
                        parts -> parts[0].toLowerCase(),
                        parts -> parts[1]
                ));

        properties.put(HOST, host);
        properties.put(PORT, String.valueOf(port));

        return properties;
    }
}