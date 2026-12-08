package com.dostoevsky.library.service;

/** Запрос без действующего токена: нужно войти заново (HTTP 401). */
public class UnauthorizedException extends LibraryException {

    public UnauthorizedException(String message) {
        super(message, 401);
    }
}
