package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.AuthorDao;
import com.dostoevsky.library.dao.BookCopyDao;
import com.dostoevsky.library.dao.BookDao;
import com.dostoevsky.library.dao.HallDao;
import com.dostoevsky.library.model.Author;
import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Hall;
import java.sql.SQLException;
import java.util.List;

/** Каталог: поиск и фильтрация книг для читателей и библиотекарей. */
public class CatalogService {

    private final BookDao bookDao = new BookDao();
    private final AuthorDao authorDao = new AuthorDao();
    private final BookCopyDao copyDao = new BookCopyDao();
    private final HallDao hallDao = new HallDao();

    public List<Book> getAllBooks() throws SQLException {
        return bookDao.findAll();
    }

    public Book getBook(String isbn) throws SQLException {
        return bookDao.findByIsbn(isbn);
    }

    /** Поиск по названию книги или ФИО автора. */
    public List<Book> search(String query) throws SQLException {
        if (query == null || query.isBlank()) {
            return bookDao.findAll();
        }
        return bookDao.search(query);
    }

    /** Фильтрация: жанр, язык, только доступные. */
    public List<Book> filter(String genre, String language, boolean onlyAvailable) throws SQLException {
        return bookDao.findAll().stream()
                .filter(b -> genre == null || genre.isBlank() || genre.equals(b.getGenre()))
                .filter(b -> language == null || language.isBlank() || language.equals(b.getLanguage()))
                .filter(b -> !onlyAvailable || b.getAvailableCopies() > 0)
                .toList();
    }

    public List<Author> getAllAuthors() throws SQLException {
        return authorDao.findAll();
    }

    public List<BookCopy> getAllCopies() throws SQLException {
        return copyDao.findAll();
    }

    public List<BookCopy> getCopiesOf(String isbn) throws SQLException {
        return copyDao.findAll().stream()
                .filter(c -> isbn.equals(c.getIsbn()))
                .toList();
    }

    public List<Hall> getAllHalls() throws SQLException {
        return hallDao.findAll();
    }
}
