package com.dostoevsky.library.dao;

import com.dostoevsky.library.model.Author;
import com.dostoevsky.library.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuthorDao {
    public List<Author> findAll() throws SQLException {
        List<Author> list = new ArrayList<>();
        String sql = "SELECT * FROM authors";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Author a = new Author();
                a.setAuthorId(rs.getInt("author_id"));
                a.setFullName(rs.getString("full_name"));
                list.add(a);
            }
        }
        return list;
    }

    public Author findById(int id) throws SQLException {
        String sql = "SELECT * FROM authors WHERE author_id = ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Author a = new Author();
                    a.setAuthorId(rs.getInt("author_id"));
                    a.setFullName(rs.getString("full_name"));
                    return a;
                }
                return null;
            }
        }
    }

    public int insert(Author author) throws SQLException {
        String sql = "INSERT INTO authors (full_name) VALUES (?)";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, author.getFullName());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    author.setAuthorId(id);
                    return id;
                }
                throw new SQLException("Failed to retrieve generated author ID");
            }
        }
    }

    public void update(Author author) throws SQLException {
        String sql = "UPDATE authors SET full_name = ? WHERE author_id = ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, author.getFullName());
            ps.setInt(2, author.getAuthorId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM authors WHERE author_id = ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
