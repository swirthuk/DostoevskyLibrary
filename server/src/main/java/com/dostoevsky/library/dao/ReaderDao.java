package com.dostoevsky.library.dao;

import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReaderDao {

    public Reader findByLogin(String login) throws SQLException {
        String sql = "SELECT * FROM readers WHERE login = ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public boolean isLoginTaken(String login) throws SQLException {
        String sql = "SELECT 1 FROM readers WHERE login = ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public List<Reader> findAll() throws SQLException {
        List<Reader> list = new ArrayList<>();
        String sql = "SELECT * FROM readers";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) { list.add(mapRow(rs)); }
        }
        return list;
    }

    public Reader findById(int id) throws SQLException {
        String sql = "SELECT * FROM readers WHERE reader_id = ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public int insert(Reader r) throws SQLException {
        String sql = "INSERT INTO readers (full_name, phone, email, reader_type, student_ticket, study_form, login, password_hash) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getFullName());
            ps.setString(2, r.getPhone());
            ps.setString(3, r.getEmail());
            ps.setString(4, r.getReaderType());
            ps.setString(5, r.getStudentTicket());
            ps.setString(6, r.getStudyForm());
            ps.setString(7, r.getLogin());
            ps.setString(8, r.getPasswordHash());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) { int id = rs.getInt(1); r.setReaderId(id); return id; }
                throw new SQLException("Failed to get generated reader ID");
            }
        }
    }

    public void update(Reader r) throws SQLException {
        String sql = "UPDATE readers SET full_name=?, phone=?, email=?, reader_type=?, student_ticket=?, study_form=?, login=?, password_hash=? WHERE reader_id=?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, r.getFullName());
            ps.setString(2, r.getPhone());
            ps.setString(3, r.getEmail());
            ps.setString(4, r.getReaderType());
            ps.setString(5, r.getStudentTicket());
            ps.setString(6, r.getStudyForm());
            ps.setString(7, r.getLogin());
            ps.setString(8, r.getPasswordHash());
            ps.setInt(9, r.getReaderId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM readers WHERE reader_id = ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Reader mapRow(ResultSet rs) throws SQLException {
        Reader r = new Reader();
        r.setReaderId(rs.getInt("reader_id"));
        r.setFullName(rs.getString("full_name"));
        r.setPhone(rs.getString("phone"));
        r.setEmail(rs.getString("email"));
        r.setReaderType(rs.getString("reader_type"));
        r.setStudentTicket(rs.getString("student_ticket"));
        r.setStudyForm(rs.getString("study_form"));
        r.setLogin(rs.getString("login"));
        r.setPasswordHash(rs.getString("password_hash"));
        return r;
    }
}
