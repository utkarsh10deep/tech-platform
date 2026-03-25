package com.flexiwms.platform.infrastructure.authentication;

public class TlsAuthentication implements Authentication {

    private final String trustStorePath;
    private final String trustStorePassword;

    protected TlsAuthentication() {
        this.trustStorePath = null;
        this.trustStorePassword = null;
    }

    public TlsAuthentication(final String trustStorePath, final String trustStorePassword) {
        this.trustStorePath = trustStorePath;
        this.trustStorePassword = trustStorePassword;
    }

    @Override
    public AuthenticationType getType() {
        return AuthenticationType.TLS;
    }

    public String getTrustStorePath() {
        return trustStorePath;
    }

    public String getTrustStorePassword() {
        return trustStorePassword;
    }
}
