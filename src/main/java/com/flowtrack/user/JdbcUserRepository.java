package com.flowtrack.user;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class JdbcUserRepository implements UserRepository {

    private static final String SELECT = "SELECT id, username, display_name, active FROM users";

    @Override
    public User insert(Connection c, String username, String displayName, String passwordHash, Set<Role> roles,
                       Instant createdAt) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users (username, display_name, password_hash, active, created_at) VALUES (?, ?, ?, 1, ?)")) {
            ps.setString(1, username);
            ps.setString(2, displayName);
            ps.setString(3, passwordHash);
            Jdbc.setInstant(ps, 4, createdAt);
            ps.executeUpdate();
        }
        long id = Jdbc.lastInsertId(c);
        writeRoles(c, id, roles);
        return new User(id, username, displayName, roles, true);
    }

    @Override
    public Optional<User> findById(Connection c, long id) throws SQLException {
        return one(c, SELECT + " WHERE id = ?", id);
    }

    @Override
    public Optional<User> findByUsername(Connection c, String username) throws SQLException {
        return one(c, SELECT + " WHERE username = ? COLLATE NOCASE", username);
    }

    @Override
    public List<User> findAll(Connection c) throws SQLException {
        List<User> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY display_name COLLATE NOCASE, id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(c, rs));
            }
        }
        return result;
    }

    @Override
    public Optional<String> passwordHash(Connection c, long userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        }
    }

    @Override
    public void updateRoles(Connection c, long userId, Set<Role> roles) throws SQLException {
        writeRoles(c, userId, roles);
    }

    @Override
    public void setActive(Connection c, long userId, boolean active) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET active = ? WHERE id = ?")) {
            Jdbc.setBoolean(ps, 1, active);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public void updatePasswordHash(Connection c, long userId, String passwordHash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public int count(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users"); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void writeRoles(Connection c, long userId, Set<Role> roles) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM user_roles WHERE user_id = ?")) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO user_roles (user_id, role) VALUES (?, ?)")) {
            for (Role r : roles) {
                ps.setLong(1, userId);
                ps.setString(2, r.name());
                ps.executeUpdate();
            }
        }
    }

    private static Optional<User> one(Connection c, String sql, Object param) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(c, rs)) : Optional.empty();
            }
        }
    }

    private static User map(Connection c, ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        Set<Role> roles = EnumSet.noneOf(Role.class);
        try (PreparedStatement ps = c.prepareStatement("SELECT role FROM user_roles WHERE user_id = ?")) {
            ps.setLong(1, id);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    roles.add(Role.valueOf(r.getString(1)));
                }
            }
        }
        return new User(id, rs.getString("username"), rs.getString("display_name"), roles, Jdbc.getBoolean(rs, "active"));
    }
}
