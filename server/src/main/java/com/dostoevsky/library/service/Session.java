package com.dostoevsky.library.service;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;

/**
 * Пользователь, от имени которого выполняется текущий HTTP-запрос.
 *
 * <p>Сервер обслуживает много запросов одновременно, поэтому «текущий пользователь»
 * не может быть обычным статическим полем — два запроса затёрли бы друг друга.
 * Пользователь хранится в {@link ThreadLocal}: Tomcat обрабатывает один запрос
 * в одном потоке, фильтр кладёт пользователя в начале запроса и обязательно
 * очищает в конце. Для кода сервисов это выглядит как раньше:
 * {@code Session.requireLibrarian()}.</p>
 */
public final class Session {

    private static final ThreadLocal<AuthenticatedUser> CURRENT = new ThreadLocal<>();

    private Session() {
    }

    /** Вызывается фильтром после проверки токена. */
    public static void start(AuthenticatedUser user) {
        CURRENT.set(user);
    }

    /** Вызывается фильтром в конце запроса, даже если была ошибка. */
    public static void logout() {
        CURRENT.remove();
    }

    public static boolean isAuthenticated() {
        return CURRENT.get() != null;
    }

    public static AuthenticatedUser current() {
        return CURRENT.get();
    }

    public static boolean isLibrarian() {
        AuthenticatedUser user = CURRENT.get();
        return user != null && user.role() == Role.LIBRARIAN;
    }

    public static boolean isReader() {
        AuthenticatedUser user = CURRENT.get();
        return user != null && user.role() == Role.READER;
    }

    /** Бросает 403, если действие доступно только библиотекарю. */
    public static void requireLibrarian() {
        if (!isLibrarian()) {
            throw new ForbiddenException("Недостаточно прав: действие доступно только библиотекарю");
        }
    }

    /** Идентификатор читателя; для библиотекаря — ошибка. */
    public static int requireReaderId() {
        if (!isReader()) {
            throw new ForbiddenException("Действие доступно только читателю");
        }
        return CURRENT.get().id();
    }
}
