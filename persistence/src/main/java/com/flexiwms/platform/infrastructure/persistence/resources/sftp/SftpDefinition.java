package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.Authentication;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;

import java.util.Objects;

public class SftpDefinition implements ResourceDefinition {

    public static final int DEFAULT_PORT = 22;
    static final String SCHEME = "sftp";

    static {
        ResourceRegistry.registerOperation(SftpDefinition.class, SftpOperations::new);
    }

    private final String host;
    private final int resolvedPort;
    private final String identifier;
    private final String resolvedHost;
    private final String fileName;
    private final String authId;
    private final Authentication authentication;

    public SftpDefinition(final String host,
                          final String fileName,
                          final String authId,
                          final Authentication authentication) {

        var user = Strings.isNullOrEmpty(authId) ? "" : authId;
        var hostPort = Settings.getInstance().getHostLookup(host);

        this.host = host;
        this.identifier = String.format("%s://%s@%s?file=%s", SCHEME, user, host, fileName);
        this.fileName = fileName;
        this.authId = authId;
        this.authentication = authentication;

        String[] parts = hostPort.split(":");
        this.resolvedHost = parts[0];
        this.resolvedPort = parts.length > 1 ? Integer.parseInt(parts[1]) : DEFAULT_PORT;
    }

    @Override
    public String getIdentifier() {
        return identifier;
    }

    @Override
    public String getScheme() {
        return SCHEME;
    }

    @Override
    public String getUri() {
        return getIdentifier();
    }

    public String getHost() {
        return host;
    }

    public int getResolvedPort() {
        return resolvedPort;
    }

    public String getResolvedHost() {
        return resolvedHost;
    }

    public String getFileName() {
        return fileName;
    }

    public String getAuthId() {
        return authId;
    }

    public Authentication getAuthentication() {
        return authentication;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        SftpDefinition that = (SftpDefinition) o;
        return resolvedPort == that.resolvedPort
                && Objects.equals(host, that.host)
                && Objects.equals(fileName, that.fileName)
                && Objects.equals(authId, that.authId)
                && Objects.equals(authentication, that.authentication);
    }

    @Override
    public int hashCode() {
        return Objects.hash(host, resolvedPort, fileName, authId, authentication);
    }
}
