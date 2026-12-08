package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.AuthorDao;
import com.dostoevsky.library.dao.BookCopyDao;
import com.dostoevsky.library.dao.BookDao;
import com.dostoevsky.library.model.Author;
import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import java.sql.SQLException;
import java.util.List;

/**
 * Управление книгами и экземплярами. Проверки ввода — здесь,
 * SQL — только в DAO.
 */
public class BookService {

    private final BookDao bookDao = new BookDao();
    private final AuthorDao authorDao = new AuthorDao();
    private final BookCopyDao copyDao = new BookCopyDao();

    // ---------- Книги ----------

    public List<Book> getAllBooks() throws SQLException {
        return bookDao.findAll();
    }

    public Book getBook(String isbn) throws SQLException {
        return bookDao.findByIsbn(isbn);
    }

    /** Добавляет книгу после проверки ISBN. Доступно только библиотекарю. */
    public void addBook(Book book) throws SQLException, LibraryException {
        Session.requireLibrarian();
        book.setIsbn(normalizeIsbn(book.getIsbn()));
        validate(book);
        if (bookDao.findByIsbn(book.getIsbn()) != null) {
            throw new LibraryException("Книга с ISBN " + book.getIsbn() + " уже есть в каталоге");
        }
        bookDao.insert(book);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Каталог",
                "Добавлена книга «" + book.getTitle() + "»");
    }

    public void updateBook(Book book) throws SQLException, LibraryException {
        Session.requireLibrarian();
        validate(book);
        bookDao.update(book);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Каталог",
                "Изменена книга «" + book.getTitle() + "»");
    }

    /** Удаление книги; при связанных экземплярах выдаётся понятное сообщение. */
    public void deleteBook(String isbn) throws SQLException, LibraryException {
        Session.requireLibrarian();
        List<BookCopy> copies = copyDao.findAll().stream()
                .filter(c -> isbn.equals(c.getIsbn()))
                .toList();
        if (!copies.isEmpty()) {
            throw new LibraryException("Нельзя удалить книгу: в библиотеке "
                    + copies.size() + " экземпляр(ов). Сначала спишите их.");
        }
        bookDao.delete(isbn);
        NotificationCenter.push(NotificationCenter.Kind.WARNING, "Каталог",
                "Удалена книга с ISBN " + isbn);
    }

    // ---------- Авторы ----------

    public List<Author> getAllAuthors() throws SQLException {
        return authorDao.findAll();
    }

    // ---------- Экземпляры ----------

    public List<BookCopy> getAllCopies() throws SQLException {
        return copyDao.findAll();
    }

    public List<BookCopy> getAvailableCopies(String isbn) throws SQLException {
        return copyDao.findAvailableByIsbn(isbn);
    }

    public void addCopy(BookCopy copy) throws SQLException, LibraryException {
        Session.requireLibrarian();
        if (copy.getIsbn() == null || copy.getIsbn().isBlank()) {
            throw new LibraryException("Не выбрана книга для экземпляра");
        }
        if (copy.getInventoryNumber() == null || copy.getInventoryNumber().isBlank()) {
            throw new LibraryException("Укажите инвентарный номер");
        }
        if (copyDao.findByInventoryNumber(copy.getInventoryNumber()) != null) {
            throw new LibraryException("Инвентарный номер " + copy.getInventoryNumber() + " уже занят");
        }
        copyDao.insert(copy);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Экземпляры",
                "Добавлен экземпляр " + copy.getInventoryNumber());
    }

    public void changeCopyStatus(int copyId, String status) throws SQLException, LibraryException {
        Session.requireLibrarian();
        if (!List.of(BookCopy.AVAILABLE, BookCopy.ISSUED, BookCopy.DAMAGED, BookCopy.WRITTEN_OFF)
                .contains(status)) {
            throw new LibraryException("Недопустимый статус экземпляра: " + status);
        }
        copyDao.updateStatus(copyId, status);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Экземпляры",
                "Статус экземпляра #" + copyId + " изменён на «" + status + "»");
    }

    /** Удаление экземпляра; при наличии истории выдач удалять нельзя. */
    public void deleteCopy(int copyId) throws SQLException, LibraryException {
        Session.requireLibrarian();
        BookCopy copy = copyDao.findById(copyId);
        if (copy == null) {
            throw new LibraryException("Экземпляр не найден");
        }
        try {
            copyDao.delete(copyId);
        } catch (SQLException e) {
            throw new LibraryException("Нельзя удалить экземпляр "
                    + copy.getInventoryNumber() + ": по нему есть история выдач", e);
        }
        NotificationCenter.push(NotificationCenter.Kind.WARNING, "Экземпляры",
                "Удалён экземпляр " + copy.getInventoryNumber());
    }

    // ---------- Валидация ----------

    /** Убирает дефисы и пробелы: «978-5-389-01234-9» → «9785389012349». */
    public static String normalizeIsbn(String raw) {
        return raw == null ? null : raw.replaceAll("[\\s-]", "");
    }

    /** ISBN-13: 13 цифр и корректная контрольная цифра. */
    public static boolean isValidIsbn13(String isbn) {
        if (isbn == null || !isbn.matches("\\d{13}")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = isbn.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : 3 * digit;
        }
        int check = (10 - (sum % 10)) % 10;
        return check == isbn.charAt(12) - '0';
    }

    private void validate(Book book) throws LibraryException {
        if (!isValidIsbn13(book.getIsbn())) {
            throw new LibraryException("ISBN должен состоять из 13 цифр с корректной контрольной цифрой");
        }
        if (book.getTitle() == null || book.getTitle().isBlank()) {
            throw new LibraryException("Название книги обязательно");
        }
        if (book.getAuthorId() <= 0) {
            throw new LibraryException("Выберите автора");
        }
    }
}
