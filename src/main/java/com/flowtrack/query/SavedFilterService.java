package com.flowtrack.query;

import com.flowtrack.api.Action;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.QueryError;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.db.Database;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Save, share, rename and delete queries. Only the owner changes a filter; a shared filter is read-only for others.
public final class SavedFilterService {

    static final int MAX_NAME = 40;

    private final Database db;
    private final JdbcSavedFilterRepository filters;
    private final QueryCompiler compiler;
    private final Clock clock;

    public SavedFilterService(Database db, JdbcSavedFilterRepository filters, QueryCompiler compiler, Clock clock) {
        this.db = db;
        this.filters = filters;
        this.compiler = compiler;
        this.clock = clock;
    }

    public SavedFilter save(String name, String queryText, Long projectId, boolean shared, User owner) {
        SavedFilter f = new SavedFilter(0, owner.id(), projectId, name == null ? "" : name.trim(), queryText == null ? "" : queryText,
                shared, clock.instant());
        check(f);
        return db.inTransaction(c -> filters.insert(c, f));
    }

    public SavedFilter update(SavedFilter changed, User actor) {
        SavedFilter current = own(changed.id(), actor);
        SavedFilter f = new SavedFilter(current.id(), current.ownerId(), changed.projectId(), changed.name().trim(),
                changed.queryText(), changed.shared(), current.createdAt());
        check(f);
        db.inTransaction(c -> {
            filters.update(c, f);
            return null;
        });
        return f;
    }

    public void delete(long filterId, User actor) {
        own(filterId, actor);
        db.inTransaction(c -> {
            filters.delete(c, filterId);
            return null;
        });
    }

    public List<SavedFilter> visibleTo(User user, long projectId) {
        return db.withConnection(c -> filters.findVisible(c, user.id(), projectId));
    }

    private void check(SavedFilter f) {
        List<String> errors = new ArrayList<>();
        if (f.name().isEmpty()) {
            errors.add("Filter name is required");
        } else if (f.name().length() > MAX_NAME) {
            errors.add("Filter name is too long (max " + MAX_NAME + ")");
        } else {
            boolean taken = db.withConnection(c -> filters.findByOwner(c, f.ownerId())).stream()
                    .anyMatch(o -> o.id() != f.id() && o.name().equalsIgnoreCase(f.name()));
            if (taken) {
                errors.add("You already have a filter named '" + f.name() + "'");
            }
        }
        Optional<QueryError> error = compiler.check(f.queryText());
        error.ifPresent(e -> errors.add("The query is not valid: " + e.message()));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private SavedFilter own(long filterId, User actor) {
        SavedFilter f = db.withConnection(c -> filters.findById(c, filterId))
                .orElseThrow(() -> NotFoundException.of("Filter", filterId));
        if (f.ownerId() != actor.id()) {
            throw new PermissionDeniedException(Action.EDIT_ISSUE, "Only the owner can change the filter '" + f.name() + "'");
        }
        return f;
    }
}
