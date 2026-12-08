package com.dostoevsky.library.session;

import com.dostoevsky.library.api.ApiException;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;

/**
 * Кто вошёл в приложение — нужно интерфейсу, чтобы показать нужные разделы
 * и спрятать недоступные кнопки.
 *
 * <p>Это только удобство: настоящие права проверяет сервер по токену,
 * поэтому подмена роли в клиенте ничего не даст — запрос всё равно получит 403.</p>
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

    /** Страховка для интерфейса: действие доступно только библиотекарю. */
    public static void requireLibrarian() {
        if (!isLibrarian()) {
            throw new ApiException(403, "Недостаточно прав: действие доступно только библиотекарю");
        }
    }

    /** Идентификатор читателя; для библиотекаря — ошибка. */
    public static int requireReaderId() {
        if (!isReader()) {
            throw new ApiException(403, "Действие доступно только читателю");
        }
        return current.id();
    }
}
