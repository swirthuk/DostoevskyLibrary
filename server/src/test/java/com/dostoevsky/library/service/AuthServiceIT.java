package com.dostoevsky.library.service;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Вход в систему, определение роли и разграничение прав. */
class AuthServiceIT {

    private final AuthService authService = new AuthService();
    private final BookService bookService = new BookService();

    @AfterEach
    void cleanup() {
        Session.logout();
    }

    @Test
    @DisplayName("Сотрудник входит с seed-паролем и получает роль библиотекаря")
    void librarianLogin() throws SQLException {
        AuthenticatedUser user = authService.login("admin", "admin123");

        assertNotNull(user);
        assertEquals(Role.LIBRARIAN, user.role());
        assertEquals("admin", user.login());
        assertTrue(user.isLibrarian());
    }

    @Test
    @DisplayName("Читатель входит и получает роль читателя")
    void readerLogin() throws SQLException {
        AuthenticatedUser user = authService.login("ivanov", "reader123");

        assertNotNull(user);
        assertEquals(Role.READER, user.role());
        assertTrue(user.displayName().contains("Иванов"));
    }

    @Test
    @DisplayName("Неверный пароль и неизвестный логин не пускают внутрь")
    void wrongCredentialsRejected() throws SQLException {
        assertNull(authService.login("admin", "wrong"));
        assertNull(authService.login("no-such-user", "admin123"));
        assertNull(authService.login("", ""));
    }

    @Test
    @DisplayName("Логин admin занят, свободный логин доступен")
    void loginAvailability() throws SQLException {
        assertTrue(authService.isLoginAvailable("admin") == false);
        assertTrue(authService.isLoginAvailable("ivanov") == false);
        assertTrue(authService.isLoginAvailable("unique_login_42"));
    }

    @Test
    @DisplayName("Читатель не может менять каталог — проверка в Service Layer")
    void readerCannotModifyCatalog() throws SQLException {
        AuthenticatedUser reader = authService.login("ivanov", "reader123");
        Session.start(reader);

        Book book = new Book();
        book.setIsbn("9785389012417");
        book.setTitle("Попытка читателя");
        book.setAuthorId(1);

        LibraryException error = assertThrows(LibraryException.class, () -> bookService.addBook(book));
        assertTrue(error.getMessage().contains("Недостаточно прав"));
    }

    @Test
    @DisplayName("Без сессии изменение каталога запрещено")
    void anonymousCannotModifyCatalog() {
        Session.logout();

        Book book = new Book();
        book.setIsbn("9785389012417");
        book.setTitle("Аноним");
        book.setAuthorId(1);

        assertThrows(LibraryException.class, () -> bookService.addBook(book));
    }
}
