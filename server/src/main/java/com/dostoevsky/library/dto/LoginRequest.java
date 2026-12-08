package com.dostoevsky.library.dto;

/** Тело запроса на вход: логин и пароль в открытом виде (по HTTPS, разумеется). */
public record LoginRequest(String login, String password) {
}
