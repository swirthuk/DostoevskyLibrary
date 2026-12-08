package com.dostoevsky.library.dto;

import com.dostoevsky.library.model.AuthenticatedUser;

/** Ответ на успешный вход: токен для следующих запросов и данные пользователя. */
public record LoginResponse(String token, AuthenticatedUser user) {
}
