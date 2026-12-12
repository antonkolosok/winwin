package com.winwin.auth.exception;

public class EmailAlreadyRegisteredException extends RuntimeException {
    public EmailAlreadyRegisteredException(Throwable cause) {
        super("Email already registered", cause);
    }
}
