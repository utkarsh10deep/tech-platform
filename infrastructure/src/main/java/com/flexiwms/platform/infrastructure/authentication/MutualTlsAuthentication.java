package com.flexiwms.platform.infrastructure.authentication;

import java.util.Optional;

public class MutualTlsAuthentication extends TlsAuthentication {

    private final String keyStorePath;
    private final String keyStorePassword;
    private String cipherSuite;

    public MutualTlsAuthentication(final String keyStorePath,
                                   final String keyStorePassword) {
        super(keyStorePath, keyStorePassword);
        this.keyStorePath = keyStorePath;
        this.keyStorePassword = keyStorePassword;
    }

    public MutualTlsAuthentication(final String keyStorePath,
                                   final String keyStorePassword,
                                   final String trustStorePath,
                                   final String trustStorePassword) {
        super(trustStorePath, trustStorePassword);
        this.keyStorePath = keyStorePath;
        this.keyStorePassword = keyStorePassword;
    }

    @Override
    public AuthenticationType getType() {
        return AuthenticationType.MUTUAL_TLS;
    }

    public String getKeyStorePath() {
        return keyStorePath;
    }

    public String getKeyStorePassword() {
        return keyStorePassword;
    }

    public void setCipherSuite(String cipherSuite) {
        this.cipherSuite = cipherSuite;
    }

    public Optional<String> getCipherSuite() {
        return Optional.ofNullable(cipherSuite);
    }
}
