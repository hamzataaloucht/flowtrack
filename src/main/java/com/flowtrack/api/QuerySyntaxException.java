package com.flowtrack.api;

// Thrown by the lexer, the parser and the query validator.
public class QuerySyntaxException extends FlowTrackException {

    private static final long serialVersionUID = 1L;

    private final transient QueryError error;

    public QuerySyntaxException(QueryError error) {
        super(error.message() + " (at position " + error.position() + ")");
        this.error = error;
    }

    public QuerySyntaxException(String message, int position) {
        this(new QueryError(message, position));
    }

    public QueryError error() {
        return error;
    }
}
