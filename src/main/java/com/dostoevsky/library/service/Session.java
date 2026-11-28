package com.dostoevsky.library.service;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;

/**
 * Текущая сессия приложения.
 *
 * <p>Разграничение прав проверяется не только скрытием кнопок: методы Service
 * вызывают {@link #requireLibrarian()}, поэтому изменение каталога невозможно
 * без активной сессии библиотекаря.</p>
 */
public final class Session {

    private static AuthenticatedUser current;

    private Session() {
    }

    public static void start(AuthenticatedUser user) {
        current = user;
    }

    public static void logout() {
        current = null;
    }

    public static boolean isAuthenticated() {
        return current != null;
    }

    public static AuthenticatedUser current() {
        return current;
    }

    public static boolean isLibrarian() {
        return current != null && current.role() == Role.LIBRARIAN;
    }

    public static boolean isReader() {
        return current != null && current.role() == Role.READER;
    }

    /** Бросает понятную ошибку, если действие доступно только библиотекарю. */
    public static void requireLibrarian() {
        if (!isLibrarian()) {
            throw new LibraryException("Недостаточно прав: действие доступно только библиотекарю");
        }
    }

    /** Идентификатор читателя; для библиотекаря — ошибка. */
    public static int requireReaderId() {
        if (!isReader()) {
            throw new LibraryException("Действие доступно только читателю");
        }
        return current.id();
    }
}
