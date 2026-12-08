package com.dostoevsky.library.api.dto;

import com.dostoevsky.library.model.AuthenticatedUser;

/** Ответ сервера на вход: токен и данные пользователя. */
public record LoginResponse(String token, AuthenticatedUser user) {
}
