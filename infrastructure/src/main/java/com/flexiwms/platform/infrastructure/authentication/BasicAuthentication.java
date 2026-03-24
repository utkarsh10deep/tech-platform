package com.flexiwms.platform.infrastructure.authentication;

public class BasicAuthentication implements Authentication {

    private final String userName;
    private final String password;

    public BasicAuthentication(final String userName, final String password) {
        this.userName = userName;
        this.password = password;
    }

    public String getUserName() {
        return userName;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public AuthenticationType getType() {
        return AuthenticationType.BASIC;
    }
}
