package com.flexiwms.platform.infrastructure.resources;

import com.flexiwms.platform.infrastructure.exceptions.TransientException;

import java.net.URI;
import java.net.URISyntaxException;

public class PlatformURI {
    private final URI uri;

    public PlatformURI(final String uriToBuild) throws URISyntaxException {
        this.uri = new URI(uriToBuild);
        if(this.uri.getScheme() == null) {
            throw new TransientException(String.format("URI is missing a scheme | uri=%s", uriToBuild));
        }

    }
    public final String getScheme() {
        return this.uri.getScheme();
    }
}
