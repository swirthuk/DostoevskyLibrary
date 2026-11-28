package com.dostoevsky.library.dao;

import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Доступ к таблице {@code book_copies} — физическим экземплярам.
 * Все запросы параметризованы; статус меняется отдельным методом.
 */
public class BookCopyDao {

    private static final String BASE_SELECT = """
            SELECT c.copy_id, c.isbn, c.inventory_number, c.status,
                   b.title AS book_title
              FROM book_copies c
              JOIN books b ON b.isbn = c.isbn
            """;

    private static final String SELECT_ALL = BASE_SELECT + " ORDER BY c.inventory_number";
    private static final String SELECT_BY_ID = BASE_SELECT + " WHERE c.copy_id = ?";
    private static final String SELECT_BY_INVENTORY = BASE_SELECT + " WHERE c.inventory_number = ?";
    private static final String SELECT_AVAILABLE_BY_ISBN =
            BASE_SELECT + " WHERE c.isbn = ? AND c.status = 'Доступен' ORDER BY c.inventory_number";
    private static final String INSERT =
            "INSERT INTO book_copies (isbn, inventory_number, status) VALUES (?,?,?)";
    private static final String UPDATE =
            "UPDATE book_copies SET isbn = ?, inventory_number = ?, status = ? WHERE copy_id = ?";
    private static final String UPDATE_STATUS = "UPDATE book_copies SET status = ? WHERE copy_id = ?";
    private static final String DELETE = "DELETE FROM book_copies WHERE copy_id = ?";

    public List<BookCopy> findAll() throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapAll(rs);
        }
    }

    public BookCopy findById(int id) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * Чтение экземпляра с блокировкой строки — для выдачи в транзакции,
     * чтобы два библиотекаря не выдали один экземпляр одновременно.
     */
    public BookCopy findByIdForUpdate(Connection con, int id) throws SQLException {
        String sql = BASE_SELECT + " WHERE c.copy_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public BookCopy findByInventoryNumber(String inventoryNumber) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_INVENTORY)) {
            ps.setString(1, inventoryNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<BookCopy> findAvailableByIsbn(String isbn) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_AVAILABLE_BY_ISBN)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public void insert(BookCopy copy) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, copy.getIsbn());
            ps.setString(2, copy.getInventoryNumber());
            ps.setString(3, copy.getStatus());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    copy.setCopyId(rs.getInt(1));
                }
            }
        }
    }

    public void update(BookCopy copy) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, copy.getIsbn());
            ps.setString(2, copy.getInventoryNumber());
            ps.setString(3, copy.getStatus());
            ps.setInt(4, copy.getCopyId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(int copyId, String status) throws SQLException {
        try (Connection con = DBUtil.getConnection()) {
            updateStatus(con, copyId, status);
        }
    }

    /** Смена статуса в рамках внешней транзакции. */
    public void updateStatus(Connection con, int copyId, String status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_STATUS)) {
            ps.setString(1, status);
            ps.setInt(2, copyId);
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private List<BookCopy> mapAll(ResultSet rs) throws SQLException {
        List<BookCopy> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return list;
    }

    private BookCopy mapRow(ResultSet rs) throws SQLException {
        BookCopy c = new BookCopy();
        c.setCopyId(rs.getInt("copy_id"));
        c.setIsbn(rs.getString("isbn"));
        c.setInventoryNumber(rs.getString("inventory_number"));
        c.setStatus(rs.getString("status"));
        c.setBookTitle(rs.getString("book_title"));
        return c;
    }
}
