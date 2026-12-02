package com.flowtrack.issue;

import com.flowtrack.api.Action;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.Project;
import com.flowtrack.api.ProjectService;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.db.Database;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ProjectServiceImpl implements ProjectService {

    private final Database db;
    private final ProjectRepository projects;
    private final ProjectValidator validator;
    private final Clock clock;

    public ProjectServiceImpl(Database db, ProjectRepository projects, ProjectValidator validator, Clock clock) {
        this.db = db;
        this.projects = projects;
        this.validator = validator;
        this.clock = clock;
    }

    @Override
    public Project create(String name, String key, String description, long workflowId, User actor) {
        Permissions.require(actor, Action.CREATE_PROJECT);
        List<String> errors = new ArrayList<>(validator.validate(name, key));
        return db.inTransaction(c -> {
            if (errors.isEmpty() && projects.findByKey(c, key).isPresent()) {
                errors.add("Key '" + key + "' is already used");
            }
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            return projects.insert(c, new Project(0, key, name.trim(), description, workflowId, actor.id(), clock.instant()));
        });
    }

    @Override
    public List<Project> findAll() {
        return db.withConnection(projects::findAll);
    }

    @Override
    public Optional<Project> findById(long id) {
        return db.withConnection(c -> projects.findById(c, id));
    }

    @Override
    public Optional<Project> findByKey(String key) {
        return db.withConnection(c -> projects.findByKey(c, key));
    }
}
