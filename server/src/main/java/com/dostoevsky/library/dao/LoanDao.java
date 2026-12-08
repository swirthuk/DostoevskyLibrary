package com.dostoevsky.library.dao;

import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Доступ к таблице {@code loans}. Статус выдачи вычисляется по датам:
 * {@code actual_return_date IS NULL} — книга ещё у читателя.
 */
public class LoanDao {

    private static final String BASE_SELECT = """
            SELECT l.loan_id, l.reader_id, l.copy_id, l.staff_id,
                   l.issue_date, l.planned_return_date, l.actual_return_date,
                   l.issue_hall_id, l.return_hall_id,
                   r.full_name AS reader_name,
                   c.inventory_number,
                   b.title AS book_title,
                   hi.name AS issue_hall_name,
                   hr.name AS return_hall_name
              FROM loans l
              JOIN readers r ON r.reader_id = l.reader_id
              JOIN book_copies c ON c.copy_id = l.copy_id
              JOIN books b ON b.isbn = c.isbn
              JOIN halls hi ON hi.hall_id = l.issue_hall_id
              LEFT JOIN halls hr ON hr.hall_id = l.return_hall_id
            """;

    private static final String SELECT_ALL = BASE_SELECT + " ORDER BY l.issue_date DESC, l.loan_id DESC";
    private static final String SELECT_BY_ID = BASE_SELECT + " WHERE l.loan_id = ?";
    private static final String SELECT_BY_READER =
            BASE_SELECT + " WHERE l.reader_id = ? ORDER BY l.issue_date DESC";
    private static final String SELECT_ACTIVE_BY_READER =
            BASE_SELECT + " WHERE l.reader_id = ? AND l.actual_return_date IS NULL"
                    + " ORDER BY l.planned_return_date";
    private static final String SELECT_OVERDUE =
            BASE_SELECT + " WHERE l.actual_return_date IS NULL AND l.planned_return_date < CURDATE()"
                    + " ORDER BY l.planned_return_date";

    private static final String INSERT = """
            INSERT INTO loans (reader_id, copy_id, staff_id, issue_date, planned_return_date,
                               actual_return_date, issue_hall_id, return_hall_id)
            VALUES (?,?,?,?,?,NULL,?,NULL)
            """;
    private static final String MARK_RETURNED = """
            UPDATE loans SET actual_return_date = ?, return_hall_id = ?, staff_id = ?
             WHERE loan_id = ?
            """;

    public List<Loan> findAll() throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapAll(rs);
        }
    }

    public Loan findById(int loanId) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, loanId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /** Чтение выдачи с блокировкой строки — для возврата в транзакции. */
    public Loan findByIdForUpdate(Connection con, int loanId) throws SQLException {
        String sql = BASE_SELECT + " WHERE l.loan_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, loanId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Loan> findByReader(int readerId) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_READER)) {
            ps.setInt(1, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public List<Loan> findActiveByReader(int readerId) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ACTIVE_BY_READER)) {
            ps.setInt(1, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public List<Loan> findOverdue() throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_OVERDUE);
             ResultSet rs = ps.executeQuery()) {
            return mapAll(rs);
        }
    }

    /** История выдач конкретного экземпляра. */
    public List<Loan> findByCopy(int copyId) throws SQLException {
        String sql = BASE_SELECT + " WHERE l.copy_id = ? ORDER BY l.issue_date DESC";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, copyId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    /** Последние операции по всей библиотеке. */
    public List<Loan> findRecent(int limit) throws SQLException {
        String sql = BASE_SELECT + " ORDER BY l.issue_date DESC, l.loan_id DESC LIMIT ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    /** Есть ли у экземпляра незакрытая выдача. */
    public boolean hasActiveLoan(int copyId) throws SQLException {
        try (Connection con = DBUtil.getConnection()) {
            return hasActiveLoan(con, copyId);
        }
    }

    /** То же в рамках транзакции — с блокировкой строк, чтобы исключить гонку. */
    public boolean hasActiveLoan(Connection con, int copyId) throws SQLException {
        String sql = "SELECT 1 FROM loans WHERE copy_id = ? AND actual_return_date IS NULL FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, copyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Вставка выдачи; вызывается внутри транзакции. */
    public void insert(Connection con, Loan loan) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, loan.getReaderId());
            ps.setInt(2, loan.getCopyId());
            ps.setInt(3, loan.getStaffId());
            ps.setDate(4, loan.getIssueDate());
            ps.setDate(5, loan.getPlannedReturnDate());
            ps.setInt(6, loan.getIssueHallId());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    loan.setLoanId(rs.getInt(1));
                }
            }
        }
    }

    /** Оформление возврата; вызывается внутри транзакции. */
    public void markReturned(Connection con, int loanId, Date returnDate,
                             int returnHallId, int staffId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MARK_RETURNED)) {
            ps.setDate(1, returnDate);
            ps.setInt(2, returnHallId);
            ps.setInt(3, staffId);
            ps.setInt(4, loanId);
            ps.executeUpdate();
        }
    }

    private List<Loan> mapAll(ResultSet rs) throws SQLException {
        List<Loan> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return list;
    }

    private Loan mapRow(ResultSet rs) throws SQLException {
        Loan l = new Loan();
        l.setLoanId(rs.getInt("loan_id"));
        l.setReaderId(rs.getInt("reader_id"));
        l.setCopyId(rs.getInt("copy_id"));
        l.setStaffId(rs.getInt("staff_id"));
        l.setIssueDate(rs.getDate("issue_date"));
        l.setPlannedReturnDate(rs.getDate("planned_return_date"));
        l.setActualReturnDate(rs.getDate("actual_return_date"));
        l.setIssueHallId(rs.getInt("issue_hall_id"));
        int returnHall = rs.getInt("return_hall_id");
        l.setReturnHallId(rs.wasNull() ? null : returnHall);
        l.setReaderName(rs.getString("reader_name"));
        l.setInventoryNumber(rs.getString("inventory_number"));
        l.setBookTitle(rs.getString("book_title"));
        l.setIssueHallName(rs.getString("issue_hall_name"));
        l.setReturnHallName(rs.getString("return_hall_name"));
        return l;
    }
}
