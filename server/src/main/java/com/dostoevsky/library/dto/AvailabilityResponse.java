package com.dostoevsky.library.dto;

/** Свободен ли логин — ответ на проверку при регистрации. */
public record AvailabilityResponse(boolean available) {
}
