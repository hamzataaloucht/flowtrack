-- FlowTrack schema, version 1.
-- Never edit this file once it is in main (its checksum would change): add V002__... instead.

-- Users and roles (Yahya)
CREATE TABLE users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE COLLATE NOCASE,
    display_name  TEXT    NOT NULL,
    password_hash TEXT    NOT NULL,
    active        INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    created_at    TEXT    NOT NULL
);

CREATE TABLE user_roles (
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role    TEXT    NOT NULL CHECK (role IN ('REPORTER', 'DEVELOPER', 'REVIEWER', 'ADMIN')),
    PRIMARY KEY (user_id, role)
);

-- Workflows (Houssam). initial_state_id stays null while the states are being inserted.
CREATE TABLE workflows (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    name             TEXT    NOT NULL UNIQUE,
    description      TEXT    NOT NULL DEFAULT '',
    initial_state_id INTEGER REFERENCES states(id),
    is_default       INTEGER NOT NULL DEFAULT 0 CHECK (is_default IN (0, 1))
);

CREATE TABLE states (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    workflow_id INTEGER NOT NULL REFERENCES workflows(id) ON DELETE CASCADE,
    name        TEXT    NOT NULL,
    category    TEXT    NOT NULL CHECK (category IN ('TODO', 'IN_PROGRESS', 'DONE')),
    position    INTEGER NOT NULL DEFAULT 0 CHECK (position >= 0),
    x           REAL    NOT NULL DEFAULT 0,
    y           REAL    NOT NULL DEFAULT 0,
    UNIQUE (workflow_id, name)
);

CREATE TABLE transitions (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    workflow_id   INTEGER NOT NULL REFERENCES workflows(id) ON DELETE CASCADE,
    from_state_id INTEGER NOT NULL REFERENCES states(id) ON DELETE CASCADE,
    to_state_id   INTEGER NOT NULL REFERENCES states(id) ON DELETE CASCADE,
    name          TEXT    NOT NULL,
    CHECK (from_state_id <> to_state_id),
    UNIQUE (from_state_id, to_state_id)
);

CREATE TABLE transition_guards (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    transition_id INTEGER NOT NULL REFERENCES transitions(id) ON DELETE CASCADE,
    guard_type    TEXT    NOT NULL CHECK (guard_type IN ('REQUIRED_FIELD', 'REQUIRED_ROLE', 'APPROVED_REVIEW', 'ASSIGNEE_ONLY')),
    parameter     TEXT    NOT NULL DEFAULT '',
    position      INTEGER NOT NULL DEFAULT 0
);

-- Projects and issues (Amine)
CREATE TABLE projects (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    project_key       TEXT    NOT NULL UNIQUE,
    name              TEXT    NOT NULL,
    description       TEXT    NOT NULL DEFAULT '',
    workflow_id       INTEGER NOT NULL REFERENCES workflows(id),
    lead_id           INTEGER NOT NULL REFERENCES users(id),
    next_issue_number INTEGER NOT NULL DEFAULT 1,
    created_at        TEXT    NOT NULL
);

CREATE TABLE components (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id INTEGER NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name       TEXT    NOT NULL,
    UNIQUE (project_id, name)
);

-- Sprints (Yahya). end_date is inclusive.
CREATE TABLE sprints (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id       INTEGER NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name             TEXT    NOT NULL,
    goal             TEXT    NOT NULL DEFAULT '',
    start_date       TEXT    NOT NULL,
    end_date         TEXT    NOT NULL,
    capacity_points  INTEGER NOT NULL DEFAULT 0 CHECK (capacity_points >= 0),
    committed_points INTEGER,
    status           TEXT    NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'ACTIVE', 'CLOSED')),
    started_at       TEXT,
    closed_at        TEXT,
    UNIQUE (project_id, name),
    CHECK (end_date >= start_date)
);

CREATE TABLE issues (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id   INTEGER NOT NULL REFERENCES projects(id),
    issue_key    TEXT    NOT NULL UNIQUE,
    type         TEXT    NOT NULL CHECK (type IN ('BUG', 'STORY', 'TASK')),
    title        TEXT    NOT NULL,
    description  TEXT    NOT NULL DEFAULT '',
    priority     INTEGER NOT NULL DEFAULT 3 CHECK (priority BETWEEN 1 AND 5),
    state_id     INTEGER NOT NULL REFERENCES states(id),
    reporter_id  INTEGER NOT NULL REFERENCES users(id),
    assignee_id  INTEGER REFERENCES users(id),
    component_id INTEGER REFERENCES components(id) ON DELETE SET NULL,
    sprint_id    INTEGER REFERENCES sprints(id) ON DELETE SET NULL,
    story_points INTEGER CHECK (story_points BETWEEN 0 AND 100),
    created_at   TEXT    NOT NULL,
    updated_at   TEXT    NOT NULL,
    resolved_at  TEXT
);

CREATE TABLE issue_labels (
    issue_id INTEGER NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    label    TEXT    NOT NULL CHECK (label = lower(label)),
    PRIMARY KEY (issue_id, label)
);

CREATE TABLE comments (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    issue_id   INTEGER NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    author_id  INTEGER NOT NULL REFERENCES users(id),
    body       TEXT    NOT NULL,
    created_at TEXT    NOT NULL,
    edited_at  TEXT
);

CREATE TABLE attachments (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    issue_id    INTEGER NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    file_name   TEXT    NOT NULL,
    stored_path TEXT    NOT NULL,
    size_bytes  INTEGER NOT NULL CHECK (size_bytes >= 0),
    uploaded_by INTEGER NOT NULL REFERENCES users(id),
    uploaded_at TEXT    NOT NULL
);

-- Written by Amine's code, read by Yahya's reports: see the history contract.
CREATE TABLE issue_history (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    issue_id   INTEGER NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    user_id    INTEGER NOT NULL REFERENCES users(id),
    field      TEXT    NOT NULL CHECK (field IN ('created', 'title', 'description', 'type', 'priority', 'state',
                                                 'assignee', 'sprint', 'story_points', 'labels', 'component')),
    old_value  TEXT,
    new_value  TEXT,
    changed_at TEXT    NOT NULL
);

-- Reviews (Houssam): every click is a new row, nothing is overwritten.
CREATE TABLE reviews (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    issue_id    INTEGER NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    reviewer_id INTEGER NOT NULL REFERENCES users(id),
    decision    TEXT    NOT NULL CHECK (decision IN ('APPROVED', 'CHANGES_REQUESTED')),
    comment     TEXT    NOT NULL DEFAULT '',
    created_at  TEXT    NOT NULL
);

-- Saved filters (Hamza). project_id null = any project.
CREATE TABLE saved_filters (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id   INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    project_id INTEGER REFERENCES projects(id) ON DELETE CASCADE,
    name       TEXT    NOT NULL,
    query_text TEXT    NOT NULL,
    shared     INTEGER NOT NULL DEFAULT 0 CHECK (shared IN (0, 1)),
    created_at TEXT    NOT NULL,
    UNIQUE (owner_id, name)
);

CREATE INDEX idx_issues_board ON issues (project_id, state_id);
CREATE INDEX idx_issues_sprint ON issues (sprint_id);
CREATE INDEX idx_issues_assignee ON issues (assignee_id);
CREATE INDEX idx_history_issue ON issue_history (issue_id, changed_at);
CREATE INDEX idx_history_field ON issue_history (field, changed_at);
CREATE INDEX idx_reviews_issue ON reviews (issue_id);
-- The database itself refuses a second active sprint in a project.
CREATE UNIQUE INDEX idx_one_active_sprint ON sprints (project_id) WHERE status = 'ACTIVE';
