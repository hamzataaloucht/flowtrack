package com.flowtrack.query;

import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import com.flowtrack.query.ast.AndExpr;
import com.flowtrack.query.ast.ComparisonExpr;
import com.flowtrack.query.ast.ContainsExpr;
import com.flowtrack.query.ast.EmptyExpr;
import com.flowtrack.query.ast.ExprVisitor;
import com.flowtrack.query.ast.Field;
import com.flowtrack.query.ast.InExpr;
import com.flowtrack.query.ast.NotExpr;
import com.flowtrack.query.ast.Operator;
import com.flowtrack.query.ast.OrExpr;
import com.flowtrack.query.ast.OrderTerm;
import com.flowtrack.query.ast.Query;
import com.flowtrack.query.ast.Value;
import com.flowtrack.query.ast.ValueKind;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/*
 * Turns a validated query into SQL (Visitor pattern: one visit method per kind of node).
 * Every value the user typed becomes a ? parameter, never part of the SQL text: no SQL injection.
 * ORDER BY columns come from the Field enum, never from the user's text.
 * One translator per query (it collects the parameters while walking the tree).
 */
public final class SqlTranslator implements ExprVisitor<String> {

    static final String USER_BY_NAME = "(SELECT u.id FROM users u WHERE u.username = ? COLLATE NOCASE)";
    static final String STATE_BY_NAME = "(SELECT s.id FROM states s WHERE s.name = ? COLLATE NOCASE)";
    static final String COMPONENT_BY_NAME = "(SELECT c.id FROM components c WHERE c.name = ? COLLATE NOCASE)";
    static final String ACTIVE_SPRINT =
            "(SELECT sp.id FROM sprints sp WHERE sp.project_id = i.project_id AND sp.status = ?)";
    static final String SPRINT_BY_NAME =
            "(SELECT sp.id FROM sprints sp WHERE sp.project_id = i.project_id AND sp.name = ? COLLATE NOCASE)";

    private final QueryContext ctx;
    private final List<Object> params = new ArrayList<>();

    private SqlTranslator(QueryContext ctx) {
        this.ctx = ctx;
    }

    public static SqlQuery translate(Query query, QueryContext ctx) {
        SqlTranslator t = new SqlTranslator(ctx);
        t.params.add(ctx.projectId());
        StringBuilder sql = new StringBuilder("SELECT i.id FROM issues i WHERE i.project_id = ?");
        if (query.hasCondition()) {
            sql.append(" AND ").append(query.where().accept(t));
        }
        String order = query.orderBy().isEmpty() ? "i.updated_at DESC"
                : query.orderBy().stream().map(SqlTranslator::orderTerm).collect(Collectors.joining(", "));
        sql.append(" ORDER BY ").append(order).append(", i.id LIMIT 500");
        return new SqlQuery(sql.toString(), t.params);
    }

    private static String orderTerm(OrderTerm term) {
        return term.field().sortColumn() + (term.descending() ? " DESC" : " ASC");
    }

    @Override
    public String visitAnd(AndExpr e) {
        return "(" + e.left().accept(this) + " AND " + e.right().accept(this) + ")";
    }

    @Override
    public String visitOr(OrExpr e) {
        return "(" + e.left().accept(this) + " OR " + e.right().accept(this) + ")";
    }

    @Override
    public String visitNot(NotExpr e) {
        return "(NOT " + e.inner().accept(this) + ")";
    }

    @Override
    public String visitComparison(ComparisonExpr e) {
        Operator op = e.op();
        if (op == Operator.EQ || op == Operator.NEQ) {
            String equals = equalsOne(e.field(), e.value());
            return op == Operator.EQ ? equals : notEquals(e.field(), equals);
        }
        String sqlOp = op.symbol();
        switch (e.field()) {
            case PRIORITY:
                params.add(priority(e.value()));
                return "i.priority " + sqlOp + " ?";
            case POINTS:
                params.add(Integer.parseInt(e.value().text()));
                return "i.story_points " + sqlOp + " ?";
            default:
                params.add(date(e.value()));
                return "substr(" + column(e.field()) + ", 1, 10) " + sqlOp + " ?";
        }
    }

    // field IN (a, b) = (field = a OR field = b); NOT IN keeps the issues where the field is empty.
    @Override
    public String visitIn(InExpr e) {
        List<String> parts = new ArrayList<>();
        for (Value v : e.values()) {
            parts.add(equalsOne(e.field(), v));
        }
        String any = parts.size() == 1 ? parts.get(0) : "(" + String.join(" OR ", parts) + ")";
        return e.negated() ? notEquals(e.field(), any) : any;
    }

    @Override
    public String visitEmpty(EmptyExpr e) {
        String empty = e.field() == Field.LABEL
                ? "NOT EXISTS (SELECT 1 FROM issue_labels l WHERE l.issue_id = i.id)"
                : column(e.field()) + " IS NULL";
        return e.negated() ? "(NOT " + empty + ")" : empty;
    }

    @Override
    public String visitContains(ContainsExpr e) {
        String pattern = "%" + escapeLike(e.value().text()) + "%";
        if (e.field() == Field.KEY) {
            params.add(pattern);
            return "i.issue_key LIKE ? ESCAPE '\\'";
        }
        params.add(pattern);
        params.add(pattern);
        return "(i.title LIKE ? ESCAPE '\\' OR i.description LIKE ? ESCAPE '\\')";
    }

    // "field = value" for every field that allows =
    private String equalsOne(Field field, Value v) {
        String text = v.text();
        switch (field) {
            case STATUS:
                params.add(text);
                return "i.state_id IN " + STATE_BY_NAME;
            case TYPE:
                params.add(IssueType.fromName(text).orElseThrow().name());
                return "i.type = ?";
            case PRIORITY:
                params.add(priority(v));
                return "i.priority = ?";
            case ASSIGNEE:
            case REPORTER:
                return column(field) + " = " + user(v);
            case LABEL:
                params.add(text.toLowerCase(Locale.ROOT));
                return "EXISTS (SELECT 1 FROM issue_labels l WHERE l.issue_id = i.id AND l.label = ?)";
            case COMPONENT:
                params.add(text);
                return "i.component_id IN " + COMPONENT_BY_NAME;
            case SPRINT:
                if (v.kind() == ValueKind.IDENT && text.equalsIgnoreCase("current")) {
                    params.add("ACTIVE");
                    return "i.sprint_id = " + ACTIVE_SPRINT;
                }
                params.add(text);
                return "i.sprint_id IN " + SPRINT_BY_NAME;
            case POINTS:
                params.add(Integer.parseInt(text));
                return "i.story_points = ?";
            case KEY:
                params.add(text);
                return "i.issue_key = ? COLLATE NOCASE";
            default:
                params.add(date(v));
                return "substr(" + column(field) + ", 1, 10) = ?";
        }
    }

    // != on an optional field also matches the issues where it is empty.
    private static String notEquals(Field field, String equals) {
        if (field.canBeEmpty() && field != Field.LABEL) {
            return "(" + column(field) + " IS NULL OR NOT " + equals + ")";
        }
        return "(NOT " + equals + ")";
    }

    private String user(Value v) {
        if (v.kind() == ValueKind.IDENT && v.text().equalsIgnoreCase("me")) {
            params.add(ctx.currentUser().id());
            return "?";
        }
        params.add(v.text());
        return USER_BY_NAME;
    }

    private static int priority(Value v) {
        return Priority.fromName(v.text()).orElseThrow().level();
    }

    // "2026-11-03" stays, "-7d" becomes the day 7 days before today. Dates compare whole days.
    private String date(Value v) {
        if (v.kind() == ValueKind.DURATION) {
            int days = Integer.parseInt(v.text().substring(1, v.text().length() - 1));
            return ctx.today().minusDays(days).toString();
        }
        return LocalDate.parse(v.text()).toString();
    }

    static String column(Field field) {
        switch (field) {
            case STATUS: return "i.state_id";
            case TYPE: return "i.type";
            case PRIORITY: return "i.priority";
            case ASSIGNEE: return "i.assignee_id";
            case REPORTER: return "i.reporter_id";
            case COMPONENT: return "i.component_id";
            case SPRINT: return "i.sprint_id";
            case POINTS: return "i.story_points";
            case CREATED: return "i.created_at";
            case UPDATED: return "i.updated_at";
            case RESOLVED: return "i.resolved_at";
            case KEY: return "i.issue_key";
            default: throw new IllegalStateException("No single column for " + field);
        }
    }

    // In LIKE, % and _ are wildcards: the user's text is escaped so it is searched as typed.
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
