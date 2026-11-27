package com.devpedrogo.authentication_module.domain.exception;

public class RefreshTokenNotFoundException extends RuntimeException {

    public RefreshTokenNotFoundException() {
        super("Refresh token não encontrado no banco de dados.");
    }
}
