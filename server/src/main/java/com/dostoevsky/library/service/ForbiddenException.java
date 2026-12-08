package com.dostoevsky.library.service;

/** Действие доступно только библиотекарю, а пользователь — читатель (HTTP 403). */
public class ForbiddenException extends LibraryException {

    public ForbiddenException(String message) {
        super(message, 403);
    }
}
