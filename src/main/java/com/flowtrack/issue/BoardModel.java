package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueChangeListener;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Project;
import com.flowtrack.api.State;
import com.flowtrack.api.TransitionCheck;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowEngine;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/*
 * The Model of the Kanban board (MVC): the columns of the project's workflow with their cards.
 * The JavaFX BoardView only draws it. The model listens to IssueService (Observer pattern):
 * when any issue of the project changes, even from another window, it reloads and tells the view.
 */
public final class BoardModel implements IssueChangeListener {

    public record Column(State state, List<Issue> cards) {
        public Column {
            cards = List.copyOf(cards);
        }
    }

    private static final Comparator<Issue> CARD_ORDER =
            Comparator.comparing((Issue i) -> i.getPriority().level()).reversed().thenComparingLong(Issue::getId);

    private final WorkflowEngine engine;
    private final IssueService issues;
    private final Project project;
    private final List<Runnable> listeners = new ArrayList<>();
    private Set<Long> visibleIds;
    private List<Column> columns = List.of();

    public BoardModel(WorkflowEngine engine, IssueService issues, Project project) {
        this.engine = engine;
        this.issues = issues;
        this.project = project;
        reload();
    }

    public List<Column> columns() {
        return columns;
    }

    // Quick filter: only these issues stay on the board; null shows everything again.
    public void showOnly(Set<Long> ids) {
        visibleIds = ids == null ? null : Set.copyOf(ids);
        reloadAndNotify();
    }

    // Asked while a card is dragged over a column: green or red before the user lets go.
    public TransitionCheck canDrop(Issue issue, long stateId, User user) {
        return engine.check(issue, stateId, user);
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    @Override
    public void onIssueChanged(Issue issue) {
        if (issue.getProjectId() == project.id()) {
            reloadAndNotify();
        }
    }

    private void reloadAndNotify() {
        reload();
        for (Runnable l : List.copyOf(listeners)) {
            l.run();
        }
    }

    private void reload() {
        List<Issue> all = issues.findByProject(project.id());
        List<Column> result = new ArrayList<>();
        for (State state : engine.states(project.workflowId())) {
            List<Issue> cards = all.stream()
                    .filter(i -> i.getStateId() == state.id())
                    .filter(i -> visibleIds == null || visibleIds.contains(i.getId()))
                    .sorted(CARD_ORDER)
                    .toList();
            result.add(new Column(state, cards));
        }
        columns = List.copyOf(result);
    }
}
