package com.flowtrack.app;

import com.flowtrack.api.Project;
import com.flowtrack.api.User;
import com.flowtrack.db.Database;
import com.flowtrack.db.MigrationRunner;
import com.flowtrack.issue.CommentService;
import com.flowtrack.issue.HistoryServiceImpl;
import com.flowtrack.issue.IssueServiceImpl;
import com.flowtrack.issue.IssueValidator;
import com.flowtrack.issue.JdbcCommentRepository;
import com.flowtrack.issue.JdbcHistoryRepository;
import com.flowtrack.issue.JdbcIssueRepository;
import com.flowtrack.issue.JdbcProjectRepository;
import com.flowtrack.issue.ProjectServiceImpl;
import com.flowtrack.issue.ProjectValidator;
import com.flowtrack.query.JdbcSavedFilterRepository;
import com.flowtrack.query.QueryCompiler;
import com.flowtrack.query.SavedFilterService;
import com.flowtrack.query.SearchServiceImpl;
import com.flowtrack.report.SprintProgressReport;
import com.flowtrack.report.VelocityReport;
import com.flowtrack.sprint.JdbcSprintRepository;
import com.flowtrack.sprint.SprintServiceImpl;
import com.flowtrack.sprint.SprintValidator;
import com.flowtrack.user.AppSession;
import com.flowtrack.user.BootstrapService;
import com.flowtrack.user.JdbcUserRepository;
import com.flowtrack.user.PasswordHasher;
import com.flowtrack.user.UserServiceImpl;
import com.flowtrack.workflow.CachingWorkflowRepository;
import com.flowtrack.workflow.DefaultWorkflowEngine;
import com.flowtrack.workflow.JdbcReviewRepository;
import com.flowtrack.workflow.JdbcWorkflowRepository;
import com.flowtrack.workflow.ReviewService;
import com.flowtrack.workflow.WorkflowService;
import com.flowtrack.workflow.WorkflowValidator;
import java.nio.file.Path;
import java.time.Clock;

/*
 * Composition root: the only place where the real classes are created and connected.
 * Everything else receives what it needs through its constructor (dependency inversion),
 * so the tests can build the same graph on an in-memory database.
 */
public final class AppContext implements AutoCloseable {

    private final Database db;
    private final Clock clock;
    private final AppSession session = new AppSession();
    private final UserServiceImpl users;
    private final BootstrapService bootstrap;
    private final ProjectServiceImpl projects;
    private final CachingWorkflowRepository workflowRepository;
    private final WorkflowService workflows;
    private final DefaultWorkflowEngine engine;
    private final IssueServiceImpl issues;
    private final HistoryServiceImpl history;
    private final ReviewService reviews;
    private final SearchServiceImpl search;
    private final SavedFilterService filters;
    private final SprintServiceImpl sprints;
    private final CommentService comments;

    private AppContext(Database db, PasswordHasher hasher, Clock clock) {
        this.db = db;
        this.clock = clock;
        new MigrationRunner(db).migrate();

        JdbcUserRepository userRepository = new JdbcUserRepository();
        users = new UserServiceImpl(db, userRepository, hasher, clock);
        bootstrap = new BootstrapService(db, userRepository, hasher, clock);
        projects = new ProjectServiceImpl(db, new JdbcProjectRepository(), new ProjectValidator(), clock);

        // Proxy: the board asks for the same workflow again and again, the database is read once.
        workflowRepository = new CachingWorkflowRepository(new JdbcWorkflowRepository(db));
        workflows = new WorkflowService(workflowRepository, new WorkflowValidator(), this::projectsUsing);
        JdbcReviewRepository reviewRepository = new JdbcReviewRepository(db);
        engine = new DefaultWorkflowEngine(workflowRepository, reviewRepository, this::userName);

        issues = new IssueServiceImpl(db, new JdbcIssueRepository(), new JdbcProjectRepository(),
                new JdbcHistoryRepository(), engine, new IssueValidator(), clock);
        history = new HistoryServiceImpl(db, new JdbcHistoryRepository());
        reviews = new ReviewService(reviewRepository, issues, clock);
        search = new SearchServiceImpl(db, issues, new QueryCompiler(), clock);
        filters = new SavedFilterService(db, new JdbcSavedFilterRepository(), new QueryCompiler(), clock);
        sprints = new SprintServiceImpl(db, new JdbcSprintRepository(), issues, new SprintValidator(), clock);
        comments = new CommentService(db, new JdbcCommentRepository(), issues, clock);
    }

    // The real application: one SQLite file, e.g. ~/.flowtrack/flowtrack.db
    public static AppContext open(Path databaseFile) {
        return new AppContext(Database.file(databaseFile), new PasswordHasher(), Clock.systemDefaultZone());
    }

    // Tests and demos: a fresh database in memory and a cheap password hash.
    public static AppContext inMemory(Clock clock) {
        return new AppContext(Database.inMemory(), new PasswordHasher(1000), clock);
    }

    // First start: the built-in workflows and the admin account. Does nothing the next times.
    // Returns true when the admin account was just created.
    public boolean firstStart() {
        workflows.installDefaults();
        return bootstrap.createAdminIfNoUsers();
    }

    private int projectsUsing(long workflowId) {
        return (int) projects.findAll().stream().filter(p -> p.workflowId() == workflowId).count();
    }

    private String userName(long userId) {
        return users.findById(userId).map(User::displayName).orElse("user #" + userId);
    }

    // Name shown for an id, or "" for null (unassigned).
    public String displayName(Long userId) {
        return userId == null ? "" : userName(userId);
    }

    // Initials shown on the cards.
    public String initials(long userId) {
        return users.findById(userId).map(User::initials).orElse("?");
    }

    public Project project(long projectId) {
        return projects.findById(projectId).orElseThrow();
    }

    public Clock clock() {
        return clock;
    }

    public Database database() {
        return db;
    }

    public AppSession session() {
        return session;
    }

    public UserServiceImpl users() {
        return users;
    }

    public ProjectServiceImpl projects() {
        return projects;
    }

    public WorkflowService workflows() {
        return workflows;
    }

    public DefaultWorkflowEngine workflowEngine() {
        return engine;
    }

    public IssueServiceImpl issues() {
        return issues;
    }

    public HistoryServiceImpl history() {
        return history;
    }

    public ReviewService reviews() {
        return reviews;
    }

    public SearchServiceImpl search() {
        return search;
    }

    public SavedFilterService savedFilters() {
        return filters;
    }

    public SprintServiceImpl sprints() {
        return sprints;
    }

    public CommentService comments() {
        return comments;
    }

    public VelocityReport velocityReport() {
        return new VelocityReport(sprints, issues);
    }

    public SprintProgressReport progressReport() {
        return new SprintProgressReport(sprints, issues);
    }

    @Override
    public void close() {
        db.close();
    }
}
