package com.flowtrack.user;

import com.flowtrack.api.Action;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.api.UserService;
import com.flowtrack.api.ValidationException;
import com.flowtrack.db.Database;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class UserServiceImpl implements UserService {

    static final int MIN_PASSWORD = 8;
    static final int MAX_DISPLAY_NAME = 40;
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._]{3,20}");

    private final Database db;
    private final UserRepository users;
    private final PasswordHasher hasher;
    private final Clock clock;

    public UserServiceImpl(Database db, UserRepository users, PasswordHasher hasher, Clock clock) {
        this.db = db;
        this.users = users;
        this.hasher = hasher;
        this.clock = clock;
    }

    // Unknown user, inactive account or wrong password all give the same empty answer:
    // the login screen must not tell which usernames exist.
    @Override
    public Optional<User> authenticate(String username, char[] password) {
        try {
            Optional<User> user = findByUsername(username);
            if (user.isEmpty() || !user.get().active()) {
                return Optional.empty();
            }
            String stored = db.withConnection(c -> users.passwordHash(c, user.get().id())).orElse("");
            return hasher.verify(password, stored) ? user : Optional.empty();
        } finally {
            PasswordHasher.clear(password);
        }
    }

    @Override
    public User create(String username, String displayName, char[] password, Set<Role> roles, User actor) {
        try {
            Permissions.require(actor, Action.MANAGE_USERS);
            String name = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
            String display = displayName == null ? "" : displayName.trim();
            List<String> errors = new ArrayList<>();
            if (!USERNAME.matcher(name).matches()) {
                errors.add("Username must be 3 to 20 characters: a-z, 0-9, '.' or '_'");
            }
            if (display.isEmpty()) {
                errors.add("Display name is required");
            } else if (display.length() > MAX_DISPLAY_NAME) {
                errors.add("Display name is too long (max " + MAX_DISPLAY_NAME + ")");
            }
            if (password == null || password.length < MIN_PASSWORD) {
                errors.add("Password must have at least " + MIN_PASSWORD + " characters");
            }
            if (roles == null || roles.isEmpty()) {
                errors.add("A user needs at least one role");
            }
            if (errors.isEmpty() && findByUsername(name).isPresent()) {
                errors.add("Username '" + name + "' is already used");
            }
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            String hash = hasher.hash(password);
            return db.inTransaction(c -> users.insert(c, name, display, hash, roles, clock.instant()));
        } finally {
            PasswordHasher.clear(password);
        }
    }

    @Override
    public User updateRoles(long userId, Set<Role> roles, User actor) {
        Permissions.require(actor, Action.MANAGE_USERS);
        if (roles == null || roles.isEmpty()) {
            throw new ValidationException("A user needs at least one role");
        }
        get(userId);
        db.inTransaction(c -> {
            users.updateRoles(c, userId, roles);
            return null;
        });
        return get(userId);
    }

    @Override
    public void changePassword(long userId, char[] oldPassword, char[] newPassword) {
        try {
            String stored = db.withConnection(c -> users.passwordHash(c, userId))
                    .orElseThrow(() -> NotFoundException.of("User", userId));
            if (!hasher.verify(oldPassword, stored)) {
                throw new ValidationException("The current password is wrong");
            }
            if (newPassword == null || newPassword.length < MIN_PASSWORD) {
                throw new ValidationException("Password must have at least " + MIN_PASSWORD + " characters");
            }
            String hash = hasher.hash(newPassword);
            db.inTransaction(c -> {
                users.updatePasswordHash(c, userId, hash);
                return null;
            });
        } finally {
            PasswordHasher.clear(oldPassword);
            PasswordHasher.clear(newPassword);
        }
    }

    @Override
    public void setActive(long userId, boolean active, User actor) {
        Permissions.require(actor, Action.MANAGE_USERS);
        if (!active && userId == actor.id()) {
            throw new ValidationException("You cannot deactivate your own account");
        }
        get(userId);
        db.inTransaction(c -> {
            users.setActive(c, userId, active);
            return null;
        });
    }

    @Override
    public Optional<User> findById(long id) {
        return db.withConnection(c -> users.findById(c, id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        return db.withConnection(c -> users.findByUsername(c, username.trim()));
    }

    @Override
    public List<User> findAll() {
        return db.withConnection(users::findAll);
    }

    private User get(long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("User", id));
    }
}
