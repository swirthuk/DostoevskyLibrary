package com.dostoevsky.library.dao;

import com.dostoevsky.library.model.LibraryStaff;
import com.dostoevsky.library.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Доступ к таблице {@code library_staff}: только ФИО, должность и учётные данные. */
public class LibraryStaffDao {

    private static final String SELECT_ALL =
            "SELECT staff_id, full_name, position, login, password_hash FROM library_staff ORDER BY full_name";
    private static final String SELECT_BY_ID =
            "SELECT staff_id, full_name, position, login, password_hash FROM library_staff WHERE staff_id = ?";
    private static final String SELECT_BY_LOGIN =
            "SELECT staff_id, full_name, position, login, password_hash FROM library_staff WHERE login = ?";
    private static final String SELECT_LOGIN_TAKEN =
            "SELECT 1 FROM library_staff WHERE login = ?";
    private static final String INSERT =
            "INSERT INTO library_staff (full_name, position, login, password_hash) VALUES (?,?,?,?)";
    private static final String UPDATE =
            "UPDATE library_staff SET full_name = ?, position = ?, login = ?, password_hash = ?"
                    + " WHERE staff_id = ?";
    private static final String DELETE = "DELETE FROM library_staff WHERE staff_id = ?";

    public List<LibraryStaff> findAll() throws SQLException {
        List<LibraryStaff> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public LibraryStaff findById(int id) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public LibraryStaff findByLogin(String login) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_LOGIN)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public boolean isLoginTaken(String login) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_LOGIN_TAKEN)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insert(LibraryStaff staff) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, staff.getFullName());
            ps.setString(2, staff.getPosition());
            ps.setString(3, staff.getLogin());
            ps.setString(4, staff.getPasswordHash());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    staff.setStaffId(rs.getInt(1));
                }
            }
        }
    }

    public void update(LibraryStaff staff) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, staff.getFullName());
            ps.setString(2, staff.getPosition());
            ps.setString(3, staff.getLogin());
            ps.setString(4, staff.getPasswordHash());
            ps.setInt(5, staff.getStaffId());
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

    private LibraryStaff mapRow(ResultSet rs) throws SQLException {
        LibraryStaff s = new LibraryStaff();
        s.setStaffId(rs.getInt("staff_id"));
        s.setFullName(rs.getString("full_name"));
        s.setPosition(rs.getString("position"));
        s.setLogin(rs.getString("login"));
        s.setPasswordHash(rs.getString("password_hash"));
        return s;
    }
}
