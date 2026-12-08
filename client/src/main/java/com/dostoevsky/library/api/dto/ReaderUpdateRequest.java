package com.dostoevsky.library.api.dto;

import com.dostoevsky.library.model.Reader;

/** Изменение карточки читателя; новый пароль — отдельно и может быть пустым. */
public record ReaderUpdateRequest(Reader reader, String newPassword) {
}
