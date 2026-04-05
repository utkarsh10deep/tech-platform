package com.flexiwms.common.unitconversion.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexiwms.platform.infrastructure.authentication.MutualTlsAuthentication;

import java.util.Optional;

public class MTLSConfig {

    @JsonProperty("name")
    private String name;

    @JsonProperty("cipherSuite")
    private String cipherSuite;

    @JsonProperty("pathToTrustStore")
    private String pathToTrustStore;

    @JsonProperty("trustStorePassword")
    private String trustStorePassword;

    @JsonProperty("pathToKeyStore")
    private String pathToKeyStore;

    @JsonProperty("keyStorePassword")
    private String keyStorePassword;

    public String getName() {
        return name;
    }

    public Optional<String> getCipherSuite() {
        return Optional.ofNullable(cipherSuite);
    }

    public String getPathToTrustStore() {
        return pathToTrustStore;
    }

    public String getPathToKeyStore() {
        return pathToKeyStore;
    }

    public String getTrustStorePassword() {
        return trustStorePassword;
    }

    public String getKeyStorePassword() {
        return keyStorePassword;
    }

    public MutualTlsAuthentication toMutualTlsAuthentication() {
        var mutualAuthentication = new MutualTlsAuthentication(
                getPathToKeyStore(),
                getKeyStorePassword(),
                getPathToTrustStore(),
                getTrustStorePassword()
        );

        getCipherSuite().ifPresent(mutualAuthentication::setCipherSuite);
        return mutualAuthentication;
    }

    public MutualTlsAuthentication toMutualTLSAuthentication() {
        return toMutualTlsAuthentication();
    }
}
