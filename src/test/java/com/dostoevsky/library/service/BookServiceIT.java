package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.BookCopyDao;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Book;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционные проверки каталога: поиск и защита ссылочной целостности.
 * Требует заполненной БД (schema.sql + seed.sql).
 */
class BookServiceIT {

    private final BookService bookService = new BookService();
    private final CatalogService catalogService = new CatalogService();
    private final BookCopyDao copyDao = new BookCopyDao();

    @BeforeEach
    void loginAsLibrarian() throws SQLException {
        AuthenticatedUser admin = new AuthService().login("admin", "admin123");
        assertNotNull(admin, "seed.sql должен содержать admin/admin123");
        Session.start(admin);
    }

    @AfterEach
    void logout() {
        Session.logout();
    }

    @Test
    @DisplayName("Поиск находит книги по автору")
    void searchesByAuthor() throws SQLException {
        List<Book> result = catalogService.search("Толстой");
        assertEquals(7, result.size(), "у Толстого 7 книг в seed.sql");
        assertTrue(result.stream().allMatch(b -> "Лев Николаевич Толстой".equals(b.getAuthorName())));
    }

    @Test
    @DisplayName("Поиск находит книгу по названию")
    void searchesByTitle() throws SQLException {
        List<Book> result = catalogService.search("идиот");
        assertEquals(1, result.size());
        assertEquals("Идиот", result.get(0).getTitle());
    }

    @Test
    @DisplayName("Книгу с экземплярами удалить нельзя — понятное сообщение")
    void deleteBookWithCopiesIsRejected() throws SQLException {
        LibraryException error = assertThrows(LibraryException.class,
                () -> bookService.deleteBook("9785389012349"));
        assertTrue(error.getMessage().contains("Нельзя удалить"),
                "ожидалось понятное сообщение, получено: " + error.getMessage());
    }

    @Test
    @DisplayName("Повторный ISBN отклоняется")
    void duplicateIsbnIsRejected() {
        Book duplicate = new Book();
        duplicate.setIsbn("9785389012349");
        duplicate.setTitle("Дубликат");
        duplicate.setAuthorId(1);
        duplicate.setYear(2020);

        LibraryException error = assertThrows(LibraryException.class,
                () -> bookService.addBook(duplicate));
        assertTrue(error.getMessage().contains("уже есть в каталоге"));
    }

    @Test
    @DisplayName("Некорректный ISBN отклоняется до обращения к БД")
    void invalidIsbnIsRejected() {
        Book bad = new Book();
        bad.setIsbn("12345");
        bad.setTitle("Плохая книга");
        bad.setAuthorId(1);

        assertThrows(LibraryException.class, () -> bookService.addBook(bad));
    }

    @Test
    @DisplayName("Занятый инвентарный номер отклоняется")
    void duplicateInventoryNumberIsRejected() throws SQLException {
        assertNotNull(copyDao.findByInventoryNumber("INV-0002"));
        var copy = new com.dostoevsky.library.model.BookCopy();
        copy.setIsbn("9785389012349");
        copy.setInventoryNumber("INV-0002");
        copy.setStatus(com.dostoevsky.library.model.BookCopy.AVAILABLE);

        LibraryException error = assertThrows(LibraryException.class,
                () -> bookService.addCopy(copy));
        assertTrue(error.getMessage().contains("уже занят"));
    }

    @Test
    @DisplayName("Экземпляр с историей выдач удалить нельзя")
    void deleteCopyWithHistoryIsRejected() throws SQLException {
        var copy = copyDao.findByInventoryNumber("INV-0001");
        LibraryException error = assertThrows(LibraryException.class,
                () -> bookService.deleteCopy(copy.getCopyId()));
        assertTrue(error.getMessage().contains("история выдач"), error.getMessage());
    }

    @Test
    @DisplayName("Фильтрация каталога по жанру, языку и доступности")
    void filtersCatalog() throws SQLException {
        assertEquals(6, catalogService.filter("Повесть", null, false).size());
        assertEquals(22, catalogService.filter(null, "Русский", false).size());
        assertTrue(catalogService.filter("Роман", null, true).stream()
                .allMatch(b -> b.getAvailableCopies() > 0));
        assertTrue(catalogService.filter("Несуществующий жанр", null, false).isEmpty());
    }

    @Test
    @DisplayName("Доступность книги считается по свободным экземплярам")
    void availableCopiesCounted() throws SQLException {
        Book idiot = catalogService.getBook("9785389012356");
        assertNotNull(idiot);
        assertEquals(2, idiot.getAvailableCopies(), "у «Идиота» два свободных экземпляра");
    }
}
