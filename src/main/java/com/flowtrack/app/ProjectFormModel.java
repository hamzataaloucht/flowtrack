package com.flowtrack.app;

import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.Project;
import com.flowtrack.api.ProjectService;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

// The "New project" dialog without JavaFX: proposes a key from the name, then creates the project.
public final class ProjectFormModel {

    private final ProjectService projects;
    private Project created;

    public ProjectFormModel(ProjectService projects) {
        this.projects = projects;
    }

    // "Mobile App" -> "MA", "FlowTrack" -> "FLO", "Été" -> "ETE" (letters only, accents removed)
    public static String suggestKey(String name) {
        String plain = Normalizer.normalize(name == null ? "" : name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^A-Za-z ]", " ").trim();
        if (plain.isEmpty()) {
            return "";
        }
        String[] words = plain.split("\\s+");
        StringBuilder key = new StringBuilder();
        if (words.length > 1) {
            for (String w : words) {
                if (key.length() < 5) {
                    key.append(w.charAt(0));
                }
            }
        } else {
            key.append(words[0], 0, Math.min(3, words[0].length()));
        }
        String result = key.toString().toUpperCase(Locale.ROOT);
        return result.length() < 2 ? (words[0] + "X").substring(0, 2).toUpperCase(Locale.ROOT) : result;
    }

    // Empty when the project was created (see created()), otherwise the message to show.
    public Optional<String> create(String name, String key, String description, long workflowId, User actor) {
        try {
            created = projects.create(name == null ? "" : name.trim(), key == null ? "" : key.trim(),
                    description == null ? "" : description.trim(), workflowId, actor);
            return Optional.empty();
        } catch (ValidationException e) {
            return Optional.of(String.join("\n", e.errors()));
        } catch (FlowTrackException e) {
            return Optional.of(e.getMessage());
        }
    }

    public Optional<Project> created() {
        return Optional.ofNullable(created);
    }
}
