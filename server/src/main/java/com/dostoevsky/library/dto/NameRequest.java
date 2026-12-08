package com.dostoevsky.library.dto;

/** Тело запроса, в котором есть только название (например, зала). */
public record NameRequest(String name) {
}
