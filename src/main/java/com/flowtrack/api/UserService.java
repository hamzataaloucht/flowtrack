package com.flowtrack.api;

import java.util.List;
import java.util.Optional;
import java.util.Set;

// Everything about user accounts. Passwords travel as char[] so they can be cleared after use.
public interface UserService {

    // Empty when the username is unknown, the account is inactive or the password is wrong.
    Optional<User> authenticate(String username, char[] password);

    // Needs MANAGE_USERS. Username: 3 to 20 characters among a-z, 0-9, '.' and '_'.
    User create(String username, String displayName, char[] password, Set<Role> roles, User actor);

    // Needs MANAGE_USERS.
    User updateRoles(long userId, Set<Role> roles, User actor);

    // The new password needs at least 8 characters.
    void changePassword(long userId, char[] oldPassword, char[] newPassword);

    // Needs MANAGE_USERS.
    void setActive(long userId, boolean active, User actor);

    Optional<User> findById(long id);

    // Case-insensitive.
    Optional<User> findByUsername(String username);

    // Sorted by display name.
    List<User> findAll();
}
