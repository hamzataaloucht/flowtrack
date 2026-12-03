package com.flowtrack.issue;

import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Session;
import com.flowtrack.api.TransitionRefusedException;
import java.util.List;

/*
 * The Controller of the board (MVC): turns a drop of a card on a column into a call to the
 * issue service, and turns the answer into what the view shows. The view never catches exceptions.
 */
public final class BoardController {

    public record DropResult(boolean moved, List<String> messages) {
        static DropResult ok() {
            return new DropResult(true, List.of());
        }

        static DropResult refused(List<String> messages) {
            return new DropResult(false, List.copyOf(messages));
        }
    }

    private final IssueService issues;
    private final Session session;

    public BoardController(IssueService issues, Session session) {
        this.issues = issues;
        this.session = session;
    }

    // The board model refreshes by itself (it listens to the issue service), so the view only shows the messages.
    public DropResult drop(long issueId, long targetStateId) {
        try {
            issues.moveTo(issueId, targetStateId, session.currentUser());
            return DropResult.ok();
        } catch (TransitionRefusedException e) {
            return DropResult.refused(e.reasons());
        } catch (FlowTrackException e) {
            return DropResult.refused(List.of(e.getMessage()));
        }
    }
}
