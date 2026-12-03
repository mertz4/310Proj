package com.bookstore.user.repository;

import com.bookstore.user.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public final class SessionRepository {

    private final Database db;

    public SessionRepository(Database db) {
        this.db = db;
    }

    public void create(String tokenHash, long userId) throws SQLException {
        String sql = "INSERT INTO sessions (token_hash, user_id) VALUES (?, ?)";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    public Optional<User> findUser(String tokenHash) throws SQLException {
        String sql = """
                SELECT u.id, u.username, u.email, u.password_hash, u.role
                FROM sessions s JOIN users u ON u.id = s.user_id
                WHERE s.token_hash = ?""";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(UserRepository.map(rs)) : Optional.empty();
            }
        }
    }

    //true if a session was deleted
    public boolean delete(String tokenHash) throws SQLException {
        String sql = "DELETE FROM sessions WHERE token_hash = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            return ps.executeUpdate() > 0;
        }
    }
}
