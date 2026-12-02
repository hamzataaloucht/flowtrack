package com.flowtrack.user;

import com.flowtrack.api.Role;
import com.flowtrack.db.Database;
import java.time.Clock;
import java.util.Set;
import java.util.logging.Logger;

// First start of the app: with no user at all, nobody could log in, so we create admin / admin1234.
public final class BootstrapService {

    public static final String ADMIN_USERNAME = "admin";
    static final String ADMIN_PASSWORD = "admin1234";
    private static final Logger LOG = Logger.getLogger(BootstrapService.class.getName());

    private final Database db;
    private final UserRepository users;
    private final PasswordHasher hasher;
    private final Clock clock;

    public BootstrapService(Database db, UserRepository users, PasswordHasher hasher, Clock clock) {
        this.db = db;
        this.users = users;
        this.hasher = hasher;
        this.clock = clock;
    }

    // Returns true when the admin was created.
    public boolean createAdminIfNoUsers() {
        return db.inTransaction(c -> {
            if (users.count(c) > 0) {
                return false;
            }
            users.insert(c, ADMIN_USERNAME, "Administrator", hasher.hash(ADMIN_PASSWORD.toCharArray()),
                    Set.of(Role.ADMIN), clock.instant());
            LOG.warning("Created the account admin / " + ADMIN_PASSWORD + ": change its password after the first login");
            return true;
        });
    }
}
