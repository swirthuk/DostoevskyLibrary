package com.dostoevsky.library.dto;

import com.dostoevsky.library.model.Reader;

/** Регистрация читателя: карточка и пароль (пароль может быть пустым — тогда без аккаунта). */
public record RegisterRequest(Reader reader, String password) {
}
