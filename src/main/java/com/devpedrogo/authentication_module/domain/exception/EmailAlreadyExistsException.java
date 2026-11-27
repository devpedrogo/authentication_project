package com.devpedrogo.authentication_module.domain.exception;

public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException() {
        super("E-mail já cadastrado no sistema.");
    }
}
