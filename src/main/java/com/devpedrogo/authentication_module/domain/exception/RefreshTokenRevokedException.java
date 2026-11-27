package com.devpedrogo.authentication_module.domain.exception;

public class RefreshTokenRevokedException extends RuntimeException {

    public RefreshTokenRevokedException() {
        super("Refresh token revogado. Por favor, faça login novamente.");
    }
}
