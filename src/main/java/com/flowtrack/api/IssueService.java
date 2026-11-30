package com.flowtrack.api;

import java.util.List;
import java.util.Optional;

// The only way to create and change issues. Every change writes its history in the same transaction
// and then notifies the listeners.
public interface IssueService {

    // Validates, gives the next key (FT-1, FT-2...), puts the issue in the workflow's initial state, records CREATED.
    Issue create(NewIssueRequest request, User actor);

    // Saves the edited fields and records one history entry per changed field.
    // Must not change stateId or sprintId: they have their own methods.
    Issue update(Issue issue, User actor);

    // Asks the workflow engine first. Refused: throws TransitionRefusedException with every reason, nothing saved.
    Issue moveTo(long issueId, long targetStateId, User actor);

    // A null sprintId puts the issue back in the backlog. Records SPRINT.
    Issue assignToSprint(long issueId, Long sprintId, User actor);

    // Needs DELETE_ISSUE.
    void delete(long issueId, User actor);

    Optional<Issue> findById(long id);

    // Same order as ids; unknown ids are skipped.
    List<Issue> findByIds(List<Long> ids);

    List<Issue> findByProject(long projectId);

    List<Issue> findBySprint(long sprintId);

    // Not in a sprint and not resolved, highest priority first.
    List<Issue> findBacklog(long projectId);

    void addListener(IssueChangeListener listener);

    void removeListener(IssueChangeListener listener);
}
