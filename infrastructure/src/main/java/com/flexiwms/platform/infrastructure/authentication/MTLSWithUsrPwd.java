package com.flexiwms.platform.infrastructure.authentication;

public record MTLSWithUsrPwd(
        String userName,
        String password,
        String keyStorePath,
        String keyStorePassword,
        String trustStorePath,
        String trustStorePassword
) implements Authentication {

    @Override
    public AuthenticationType getType() {
        return AuthenticationType.MTLS_WITH_USR_PWD;
    }
}

