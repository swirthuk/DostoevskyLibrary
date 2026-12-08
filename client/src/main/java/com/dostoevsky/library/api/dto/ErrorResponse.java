package com.dostoevsky.library.api.dto;

/** Ошибка, которую сервер присылает в теле ответа. */
public record ErrorResponse(String error) {
}
