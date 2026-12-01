package com.flowtrack.query;

import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.query.ast.AndExpr;
import com.flowtrack.query.ast.ComparisonExpr;
import com.flowtrack.query.ast.ContainsExpr;
import com.flowtrack.query.ast.EmptyExpr;
import com.flowtrack.query.ast.ExprVisitor;
import com.flowtrack.query.ast.Field;
import com.flowtrack.query.ast.FieldKind;
import com.flowtrack.query.ast.InExpr;
import com.flowtrack.query.ast.NotExpr;
import com.flowtrack.query.ast.Operator;
import com.flowtrack.query.ast.OrExpr;
import com.flowtrack.query.ast.OrderTerm;
import com.flowtrack.query.ast.Query;
import com.flowtrack.query.ast.Value;
import com.flowtrack.query.ast.ValueKind;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/*
 * Checks the meaning of a parsed query (rules Q1-Q6), what the grammar alone cannot see:
 * "type > bug" parses fine but makes no sense. A visitor over the tree; the first problem
 * is thrown with the position of the faulty word.
 */
public final class QueryValidator implements ExprVisitor<Void> {

    public void validate(Query query) {
        if (query.hasCondition()) {
            query.where().accept(this);
        }
        for (OrderTerm term : query.orderBy()) {
            if (!term.field().sortable()) {
                throw new QuerySyntaxException("Cannot sort by '" + term.field().fieldName() + "'", term.position());
            }
        }
    }

    @Override
    public Void visitAnd(AndExpr e) {
        e.left().accept(this);
        e.right().accept(this);
        return null;
    }

    @Override
    public Void visitOr(OrExpr e) {
        e.left().accept(this);
        e.right().accept(this);
        return null;
    }

    @Override
    public Void visitNot(NotExpr e) {
        e.inner().accept(this);
        return null;
    }

    @Override
    public Void visitComparison(ComparisonExpr e) {
        checkOperator(e.field(), e.op(), e.position());
        checkValue(e.field(), e.value());
        return null;
    }

    @Override
    public Void visitIn(InExpr e) {
        checkOperator(e.field(), Operator.IN, e.position());
        for (Value v : e.values()) {
            checkValue(e.field(), v);
        }
        return null;
    }

    @Override
    public Void visitEmpty(EmptyExpr e) {
        if (!e.field().canBeEmpty()) {
            throw new QuerySyntaxException("Field '" + e.field().fieldName() + "' is never empty", e.position());
        }
        return null;
    }

    @Override
    public Void visitContains(ContainsExpr e) {
        checkOperator(e.field(), Operator.CONTAINS, e.position());
        return null;
    }

    // Q1
    private static void checkOperator(Field field, Operator op, int position) {
        if (!field.allows(op)) {
            throw new QuerySyntaxException("Operator '" + op.symbol() + "' cannot be used with field '"
                    + field.fieldName() + "'", position);
        }
    }

    // Q2 to Q5
    private static void checkValue(Field field, Value v) {
        String text = v.text();
        String lower = text.toLowerCase(Locale.ROOT);
        boolean keyword = v.kind() == ValueKind.IDENT;
        if (keyword && lower.equals("me") && field.kind() != FieldKind.USER) {
            throw new QuerySyntaxException("'me' can only be used with assignee or reporter", v.position());
        }
        if (keyword && lower.equals("current") && field != Field.SPRINT) {
            throw new QuerySyntaxException("'current' can only be used with sprint", v.position());
        }
        if (field == Field.PRIORITY && Priority.fromName(text).isEmpty()) {
            throw new QuerySyntaxException("Unknown priority '" + text + "' (use lowest, low, medium, high, highest)", v.position());
        }
        if (field == Field.TYPE && IssueType.fromName(text).isEmpty()) {
            throw new QuerySyntaxException("Unknown type '" + text + "' (use bug, story, task)", v.position());
        }
        if (field.kind() == FieldKind.NUMBER && v.kind() != ValueKind.NUMBER) {
            throw new QuerySyntaxException("Field '" + field.fieldName() + "' needs a number", v.position());
        }
        if (field.kind() == FieldKind.DATE && !isDate(v)) {
            throw new QuerySyntaxException("Invalid date '" + text + "' (use YYYY-MM-DD or -7d)", v.position());
        }
    }

    private static boolean isDate(Value v) {
        if (v.kind() == ValueKind.DURATION) {
            return true;
        }
        try {
            LocalDate.parse(v.text());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
