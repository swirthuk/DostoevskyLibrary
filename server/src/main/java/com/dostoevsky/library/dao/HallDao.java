package com.dostoevsky.library.dao;

import com.dostoevsky.library.model.Hall;
import com.dostoevsky.library.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Доступ к таблице {@code halls} (только идентификатор и название). */
public class HallDao {

    private static final String SELECT_ALL = "SELECT hall_id, name FROM halls ORDER BY name";
    private static final String SELECT_BY_ID = "SELECT hall_id, name FROM halls WHERE hall_id = ?";
    private static final String INSERT = "INSERT INTO halls (name) VALUES (?)";
    private static final String UPDATE = "UPDATE halls SET name = ? WHERE hall_id = ?";
    private static final String DELETE = "DELETE FROM halls WHERE hall_id = ?";

    public List<Hall> findAll() throws SQLException {
        List<Hall> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Hall findById(int id) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public void insert(Hall hall) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, hall.getName());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    hall.setHallId(rs.getInt(1));
                }
            }
        }
    }

    public void update(Hall hall) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, hall.getName());
            ps.setInt(2, hall.getHallId());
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

    private Hall mapRow(ResultSet rs) throws SQLException {
        Hall h = new Hall();
        h.setHallId(rs.getInt("hall_id"));
        h.setName(rs.getString("name"));
        return h;
    }
}
