package com.devpedrogo.authentication_module.domain.exception;

public class RefreshTokenExpiredException extends RuntimeException {

    public RefreshTokenExpiredException() {
        super("Refresh token expirado. Por favor, faça login novamente.");
    }
}
