package com.dostoevsky.library.api.dto;

/** Тело запроса на вход. */
public record LoginRequest(String login, String password) {
}
