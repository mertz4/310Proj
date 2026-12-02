package com.bookstore.user.service;

/**
 * A request the service refuses, with a message safe to show the user.
 * The service layer only says *what kind* of problem it is; the HTTP layer picks the status code.
 */
public class ServiceException extends RuntimeException {

    public enum Kind { INVALID_INPUT, UNAUTHORIZED, CONFLICT }

    private final Kind kind;

    private ServiceException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    public static ServiceException invalidInput(String message) {
        return new ServiceException(Kind.INVALID_INPUT, message);
    }

    public static ServiceException unauthorized(String message) {
        return new ServiceException(Kind.UNAUTHORIZED, message);
    }

    public static ServiceException conflict(String message) {
        return new ServiceException(Kind.CONFLICT, message);
    }
}
