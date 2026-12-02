package com.flowtrack.user;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// SQL over the tables users and user_roles. Usernames are compared ignoring case.
public interface UserRepository {

    User insert(Connection c, String username, String displayName, String passwordHash, Set<Role> roles, Instant createdAt)
            throws SQLException;

    Optional<User> findById(Connection c, long id) throws SQLException;

    Optional<User> findByUsername(Connection c, String username) throws SQLException;

    // Sorted by display name.
    List<User> findAll(Connection c) throws SQLException;

    Optional<String> passwordHash(Connection c, long userId) throws SQLException;

    void updateRoles(Connection c, long userId, Set<Role> roles) throws SQLException;

    void setActive(Connection c, long userId, boolean active) throws SQLException;

    void updatePasswordHash(Connection c, long userId, String passwordHash) throws SQLException;

    int count(Connection c) throws SQLException;
}
