package com.dostoevsky.library.model;

/**
 * Вошедший пользователь: сотрудник библиотеки или читатель.
 * Хранится в {@link com.dostoevsky.library.session.Session}.
 */
public record AuthenticatedUser(int id, String login, String displayName, Role role) {

    public static AuthenticatedUser librarian(int staffId, String login, String displayName) {
        return new AuthenticatedUser(staffId, login, displayName, Role.LIBRARIAN);
    }

    public static AuthenticatedUser reader(int readerId, String login, String displayName) {
        return new AuthenticatedUser(readerId, login, displayName, Role.READER);
    }

    public boolean isLibrarian() {
        return role == Role.LIBRARIAN;
    }
}
