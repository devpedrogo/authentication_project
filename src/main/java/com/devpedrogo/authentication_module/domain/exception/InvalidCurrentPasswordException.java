package com.devpedrogo.authentication_module.domain.exception;

public class InvalidCurrentPasswordException extends RuntimeException {

    public InvalidCurrentPasswordException() {
        super("A senha atual está incorreta.");
    }
}
