package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.Authentication;
import com.flexiwms.platform.infrastructure.authentication.BasicAuthentication;
import com.flexiwms.platform.infrastructure.resources.Resource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;

import java.net.URI;
import java.net.URISyntaxException;

public class SftpResource implements Resource {

    static final String SCHEME = "sftp";

    @Override
    public String getScheme() {
        return SCHEME;
    }

    @Override
    public ResourceDefinition parse(String uriString) throws URISyntaxException {
        final var uri = new URI(uriString);
        final var parameters = ResourceUtil.parse(uriString);
        final var broker = uri.getAuthority();
        final var fileName = parameters.getStringOrDefault("file", "");
        final var authId = parameters.getStringOrDefault("authId", "");

        if (fileName.isEmpty()) {
            throw new IllegalArgumentException("A file path must be provided");
        }

        if (Strings.isNullOrEmpty(authId)) {
            throw new IllegalArgumentException("An authid must by provided to connect to the SFTP server");
        }

        var authentication = getAuthentication(authId);
        return new SftpDefinition(broker, fileName, authId, authentication);
    }

    private Authentication getAuthentication(String authId) {
        final var authentication = Settings.getInstance().getAuthentication(authId);
        if (!(authentication instanceof BasicAuthentication)) {
            throw new IllegalArgumentException("Basic Authentication is required to create a sftp connection.");
        }

        return authentication;
    }
}
