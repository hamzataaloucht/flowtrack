package com.flowtrack.issue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

// Rules of the "new project" form. The unique key is checked by the project service (it needs the database).
public class ProjectValidator {

    static final int MAX_NAME = 60;
    private static final Pattern KEY = Pattern.compile("[A-Z]{2,5}");

    public List<String> validate(String name, String key) {
        List<String> errors = new ArrayList<>();
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) {
            errors.add("Project name is required");
        } else if (n.length() > MAX_NAME) {
            errors.add("Project name is too long (max " + MAX_NAME + ")");
        }
        if (key == null || !KEY.matcher(key).matches()) {
            errors.add("Key must be 2 to 5 capital letters");
        }
        return errors;
    }
}
