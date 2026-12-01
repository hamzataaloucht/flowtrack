package com.flowtrack.workflow;

import com.flowtrack.api.Role;
import com.flowtrack.api.ValidationException;
import java.util.Locale;

/*
 * Builds a guard from what is stored in the database (type + parameter text).
 * The repository and the designer never call "new XxxGuard" themselves, so they do not depend
 * on the concrete guard classes. A bad parameter gives a ValidationException with a clear message.
 */
public final class GuardRuleFactory {

    private GuardRuleFactory() {
    }

    public static GuardRule create(String typeName, String parameter) {
        GuardType type = GuardType.fromName(typeName)
                .orElseThrow(() -> new ValidationException("Unknown guard type '" + typeName + "'"));
        return create(type, parameter);
    }

    public static GuardRule create(GuardType type, String parameter) {
        String p = parameter == null ? "" : parameter.trim();
        switch (type) {
            case REQUIRED_FIELD:
                return new RequiredFieldGuard(IssueField.fromName(p)
                        .orElseThrow(() -> new ValidationException("Unknown field '" + p + "'")));
            case REQUIRED_ROLE:
                return new RequiredRoleGuard(role(p));
            case APPROVED_REVIEW:
                return new ApprovedReviewGuard(approvals(p));
            case ASSIGNEE_ONLY:
                return new AssigneeOnlyGuard();
            default:
                throw new IllegalStateException("Unknown guard type " + type);
        }
    }

    private static Role role(String p) {
        try {
            return Role.valueOf(p.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Unknown role '" + p + "'");
        }
    }

    private static int approvals(String p) {
        try {
            int n = Integer.parseInt(p);
            if (n >= 1 && n <= 5) {
                return n;
            }
        } catch (NumberFormatException e) {
            // same message as an out-of-range number
        }
        throw new ValidationException("Minimum approvals must be 1 to 5");
    }
}
