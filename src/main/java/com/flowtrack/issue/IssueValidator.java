package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.ValidationException;
import java.util.ArrayList;
import java.util.List;

/*
 * Checks the fields of an issue before it is saved and returns every problem at once,
 * so the form can show them all. Rules that need the database (assignee, component)
 * are checked by the issue service.
 */
public class IssueValidator {

    private final IssueCheck chain;

    public IssueValidator() {
        chain = new TitleCheck();
        chain.then(new DescriptionCheck())
                .then(new StoryPointsCheck())
                .then(new LabelsCheck());
    }

    public List<String> validate(NewIssueRequest request) {
        return run(IssueDraft.of(request));
    }

    public List<String> validate(Issue issue) {
        return run(IssueDraft.of(issue));
    }

    public void requireValid(NewIssueRequest request) {
        throwIfAny(validate(request));
    }

    public void requireValid(Issue issue) {
        throwIfAny(validate(issue));
    }

    private List<String> run(IssueDraft draft) {
        List<String> errors = new ArrayList<>();
        chain.check(draft, errors);
        return errors;
    }

    private static void throwIfAny(List<String> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
