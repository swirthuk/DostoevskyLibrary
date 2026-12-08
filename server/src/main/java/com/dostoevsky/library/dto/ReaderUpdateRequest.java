package com.dostoevsky.library.dto;

import com.dostoevsky.library.model.Reader;

/** Изменение карточки читателя; новый пароль передаётся отдельно и может быть пустым. */
public record ReaderUpdateRequest(Reader reader, String newPassword) {
}
