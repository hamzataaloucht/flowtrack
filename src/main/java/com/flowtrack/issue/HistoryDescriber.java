package com.flowtrack.issue;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;

/*
 * Turns a history row into a sentence for the History tab,
 * e.g. "Amine moved FT-3 from In Progress to In Review".
 * The names of users, states, sprints and components come from a Names lookup,
 * so this class needs no database and is easy to test.
 */
public final class HistoryDescriber {

    public interface Names {
        String user(long id);

        String state(long id);

        String sprint(long id);

        String component(long id);
    }

    private final Names names;

    public HistoryDescriber(Names names) {
        this.names = names;
    }

    public String describe(HistoryEntry e, String issueKey) {
        String who = names.user(e.userId());
        String oldV = e.oldValue();
        String newV = e.newValue();
        switch (e.field()) {
            case CREATED:
                return who + " created " + issueKey;
            case STATE:
                return who + " moved " + issueKey + " from " + names.state(id(oldV)) + " to " + names.state(id(newV));
            case ASSIGNEE:
                return newV == null ? who + " unassigned " + issueKey
                        : who + " assigned " + issueKey + " to " + names.user(id(newV));
            case SPRINT:
                return newV == null ? who + " moved " + issueKey + " to the backlog"
                        : who + " added " + issueKey + " to " + names.sprint(id(newV));
            case PRIORITY:
                return who + " changed the priority of " + issueKey + " from " + priority(oldV) + " to " + priority(newV);
            case TYPE:
                return who + " changed the type of " + issueKey + " from " + type(oldV) + " to " + type(newV);
            case STORY_POINTS:
                return newV == null ? who + " removed the story points of " + issueKey
                        : who + " set the story points of " + issueKey + " to " + newV;
            case LABELS:
                return newV == null ? who + " removed the labels of " + issueKey
                        : who + " changed the labels of " + issueKey + " to " + newV.replace(",", ", ");
            case TITLE:
                return who + " renamed " + issueKey + " to \"" + newV + "\"";
            case DESCRIPTION:
                return who + " edited the description of " + issueKey;
            case COMPONENT:
                return newV == null ? who + " removed the component of " + issueKey
                        : who + " moved " + issueKey + " to component " + names.component(id(newV));
            default:
                throw new IllegalStateException("Unknown field " + e.field());
        }
    }

    private static long id(String text) {
        return Long.parseLong(text);
    }

    private static String priority(String level) {
        return Priority.fromLevel(Integer.parseInt(level)).label();
    }

    private static String type(String name) {
        return IssueType.valueOf(name).label();
    }
}
