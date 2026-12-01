package com.flowtrack.query;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.QueryError;
import com.flowtrack.api.SearchService;
import com.flowtrack.api.User;
import com.flowtrack.db.Database;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/*
 * Runs a query: the compiler gives SQL with ? placeholders, we bind the values with a
 * PreparedStatement, get the matching ids in order, and let IssueService load the issues.
 */
public final class SearchServiceImpl implements SearchService {

    private final Database db;
    private final IssueService issues;
    private final QueryCompiler compiler;
    private final Clock clock;

    public SearchServiceImpl(Database db, IssueService issues, QueryCompiler compiler, Clock clock) {
        this.db = db;
        this.issues = issues;
        this.compiler = compiler;
        this.clock = clock;
    }

    @Override
    public List<Issue> search(String query, long projectId, User currentUser) {
        SqlQuery sql = compiler.compile(query, new QueryContext(projectId, currentUser, LocalDate.now(clock)));
        List<Long> ids = db.withConnection(c -> {
            List<Long> found = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql.sql())) {
                for (int i = 0; i < sql.parameters().size(); i++) {
                    ps.setObject(i + 1, sql.parameters().get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        found.add(rs.getLong(1));
                    }
                }
            }
            return found;
        });
        return issues.findByIds(ids);
    }

    @Override
    public Optional<QueryError> validate(String query, long projectId, User currentUser) {
        return compiler.check(query);
    }
}
