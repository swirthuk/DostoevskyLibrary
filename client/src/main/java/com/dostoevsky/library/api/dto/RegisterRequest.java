package com.dostoevsky.library.api.dto;

import com.dostoevsky.library.model.Reader;

/** Регистрация читателя (пароль может быть пустым — тогда без аккаунта). */
public record RegisterRequest(Reader reader, String password) {
}
