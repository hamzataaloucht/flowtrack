package com.flowtrack.api;

import java.util.List;
import java.util.Optional;

// Runs a query written in the FlowTrack query language, e.g. "type = bug AND assignee = me".
public interface SearchService {

    // Issues of the project matching the query. An empty query returns every issue of the project.
    // Throws QuerySyntaxException when the query is not valid.
    List<Issue> search(String query, long projectId, User currentUser);

    // Same checks as search, without running SQL. Used to show errors while the user types.
    Optional<QueryError> validate(String query, long projectId, User currentUser);
}
