package com.flowtrack.query;

import com.flowtrack.api.QueryError;
import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.query.ast.Query;
import java.util.Optional;

/*
 * Facade pattern: the search service and the search screen call one method and never see
 * the lexer, the parser, the validator and the translator behind it.
 */
public final class QueryCompiler {

    // Text -> SQL. Throws QuerySyntaxException with the position of the first problem.
    public SqlQuery compile(String text, QueryContext ctx) {
        return SqlTranslator.translate(parse(text), ctx);
    }

    // For live error display while the user types: empty when the query is fine.
    public Optional<QueryError> check(String text) {
        try {
            parse(text);
            return Optional.empty();
        } catch (QuerySyntaxException e) {
            return Optional.of(e.error());
        }
    }

    private static Query parse(String text) {
        Query query = Parser.parse(text);
        new QueryValidator().validate(query);
        return query;
    }
}
