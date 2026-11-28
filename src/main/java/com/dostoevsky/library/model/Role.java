package com.dostoevsky.library.model;

/** Роль пользователя в системе. */
public enum Role {
    LIBRARIAN("Библиотекарь"),
    READER("Читатель");

    private final String title;

    Role(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
