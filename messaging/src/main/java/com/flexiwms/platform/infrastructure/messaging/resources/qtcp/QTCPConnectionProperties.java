package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import com.google.common.base.Strings;

import static com.google.common.base.Preconditions.checkArgument;

public class QTCPConnectionProperties {

    private final String uriString;
    private final String host;
    private int port = -1;
    private final boolean useHeader;
    private final String header;
    private final String trailer;

    public QTCPConnectionProperties(String uriString, String host, int port, boolean useHeader, String header, String trailer) {
        checkArgument(!Strings.isNullOrEmpty(host), "host value is mandatory");
        checkArgument(port != -1, "port value is mandatory");

        if (Strings.isNullOrEmpty(trailer)) {
            throw new IllegalArgumentException("Trailer cannot be null or empty");
        }

        if (useHeader && Strings.isNullOrEmpty(header)) {
            throw new IllegalArgumentException("If a header will be used it cannot be null or empty");
        }

        this.uriString = uriString;
        this.host = host;
        this.port = port;
        this.useHeader = useHeader;
        this.header = header;
        this.trailer = trailer;
    }

    public String getUriString() {
        return uriString;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public boolean getUseHeader() {
        return useHeader;
    }

    public String getHeader() {
        return header;
    }

    public String getTrailer() {
        return trailer;
    }
}
