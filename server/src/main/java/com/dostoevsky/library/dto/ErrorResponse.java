package com.dostoevsky.library.dto;

/** Единый формат ошибки: клиент показывает текст в диалоговом окне. */
public record ErrorResponse(String error) {
}
