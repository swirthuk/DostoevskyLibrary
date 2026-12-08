package com.dostoevsky.library.dao;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Доступ к таблице {@code books}. Первичный ключ — ISBN.
 * Чтение сразу отдаёт имя автора и число доступных экземпляров.
 */
public class BookDao {

    private static final String BASE_SELECT = """
            SELECT b.isbn, b.title, b.`year`, b.publisher, b.series, b.language,
                   b.genre, b.classification, b.author_id,
                   a.full_name AS author_name,
                   (SELECT COUNT(*) FROM book_copies c
                     WHERE c.isbn = b.isbn AND c.status = 'Доступен') AS available_copies
              FROM books b
              JOIN authors a ON a.author_id = b.author_id
            """;

    private static final String SELECT_ALL = BASE_SELECT + " ORDER BY b.title";
    private static final String SELECT_BY_ISBN = BASE_SELECT + " WHERE b.isbn = ?";
    private static final String SELECT_BY_TITLE_OR_AUTHOR = BASE_SELECT
            + " WHERE b.title LIKE ? OR a.full_name LIKE ? ORDER BY b.title";
    private static final String INSERT =
            "INSERT INTO books (isbn, title, `year`, publisher, series, language, genre, classification, author_id)"
                    + " VALUES (?,?,?,?,?,?,?,?,?)";
    private static final String UPDATE =
            "UPDATE books SET title = ?, `year` = ?, publisher = ?, series = ?, language = ?,"
                    + " genre = ?, classification = ?, author_id = ? WHERE isbn = ?";
    private static final String DELETE = "DELETE FROM books WHERE isbn = ?";

    public List<Book> findAll() throws SQLException {
        List<Book> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Book findByIsbn(String isbn) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_ISBN)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /** Поиск по названию книги или по ФИО автора. */
    public List<Book> search(String query) throws SQLException {
        String pattern = "%" + query.trim() + "%";
        List<Book> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_TITLE_OR_AUTHOR)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public void insert(Book book) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setInt(3, book.getYear());
            ps.setString(4, book.getPublisher());
            ps.setString(5, book.getSeries());
            ps.setString(6, book.getLanguage());
            ps.setString(7, book.getGenre());
            ps.setString(8, book.getClassification());
            ps.setInt(9, book.getAuthorId());
            ps.executeUpdate();
        }
    }

    public void update(Book book) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, book.getTitle());
            ps.setInt(2, book.getYear());
            ps.setString(3, book.getPublisher());
            ps.setString(4, book.getSeries());
            ps.setString(5, book.getLanguage());
            ps.setString(6, book.getGenre());
            ps.setString(7, book.getClassification());
            ps.setInt(8, book.getAuthorId());
            ps.setString(9, book.getIsbn());
            ps.executeUpdate();
        }
    }

    public void delete(String isbn) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setString(1, isbn);
            ps.executeUpdate();
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.setIsbn(rs.getString("isbn"));
        b.setTitle(rs.getString("title"));
        b.setYear(rs.getInt("year"));
        b.setPublisher(rs.getString("publisher"));
        b.setSeries(rs.getString("series"));
        b.setLanguage(rs.getString("language"));
        b.setGenre(rs.getString("genre"));
        b.setClassification(rs.getString("classification"));
        b.setAuthorId(rs.getInt("author_id"));
        b.setAuthorName(rs.getString("author_name"));
        b.setAvailableCopies(rs.getInt("available_copies"));
        return b;
    }
}
