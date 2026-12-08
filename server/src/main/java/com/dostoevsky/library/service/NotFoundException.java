package com.dostoevsky.library.service;

/** Запрошенный объект не найден (HTTP 404). */
public class NotFoundException extends LibraryException {

    public NotFoundException(String message) {
        super(message, 404);
    }
}
