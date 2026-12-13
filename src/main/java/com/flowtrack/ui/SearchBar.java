package com.flowtrack.ui;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Project;
import com.flowtrack.api.QueryError;
import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.api.SearchService;
import com.flowtrack.api.Session;
import com.flowtrack.app.ScreenMediator;
import com.flowtrack.query.SavedFilter;
import com.flowtrack.query.SavedFilterService;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

// Query field with live validation, Search / Clear, and the saved filters of the project.
public final class SearchBar extends HBox implements ScreenMediator.SearchPanel {

    private final SearchService search;
    private final SavedFilterService filters;
    private final Session session;
    private final TextField query = new TextField();
    private final Label error = new Label();
    private final ComboBox<SavedFilter> saved = new ComboBox<>();
    private Project project;
    private Consumer<List<Issue>> onResults = r -> { };
    private Runnable onClear = () -> { };
    private Consumer<String> onError = m -> { };
    private Consumer<String> onInfo = m -> { };
    private boolean errorShown;

    public SearchBar(SearchService search, SavedFilterService filters, Session session) {
        this.search = search;
        this.filters = filters;
        this.session = session;

        query.setPromptText("type = bug AND assignee = me");
        query.setPrefColumnCount(30);
        HBox.setHgrow(query, Priority.ALWAYS);
        query.textProperty().addListener((obs, old, text) -> validate(text));
        query.setOnAction(e -> run());
        error.setStyle("-fx-text-fill: #c62828;");

        Button go = new Button("Search");
        go.setOnAction(e -> run());
        Button clear = new Button("Clear");
        clear.setOnAction(e -> {
            query.clear();
            onClear.run();
        });
        Button save = new Button("Save filter");
        save.setOnAction(e -> saveFilter());

        saved.setPromptText("Saved filters");
        saved.setCellFactory(list -> filterCell());
        saved.setButtonCell(filterCell());
        saved.setOnAction(e -> {
            SavedFilter f = saved.getValue();
            if (f != null) {
                query.setText(f.queryText());
                run();
            }
        });

        setSpacing(6);
        getChildren().addAll(query, go, clear, saved, save, error);
    }

    private static ListCell<SavedFilter> filterCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(SavedFilter f, boolean empty) {
                super.updateItem(f, empty);
                setText(empty || f == null ? null : f.name() + (f.shared() ? " (shared)" : ""));
            }
        };
    }

    public void setOnResults(Consumer<List<Issue>> onResults) {
        this.onResults = onResults;
    }

    public void setOnClear(Runnable onClear) {
        this.onClear = onClear;
    }

    public void setOnInfo(Consumer<String> onInfo) {
        this.onInfo = onInfo;
    }

    public void setOnError(Consumer<String> onError) {
        this.onError = onError;
    }

    private void showError(String message) {
        errorShown = true;
        onError.accept(message);
    }

    private void validate(String text) {
        if (project == null || !session.isLoggedIn()) {
            return;
        }
        Optional<QueryError> problem = search.validate(text, project.id(), session.currentUser());
        error.setText(problem.map(p -> p.message() + " (at " + p.position() + ")").orElse(""));
        // the query is fine again: the old error of the status bar is not true any more
        if (problem.isEmpty() && errorShown) {
            errorShown = false;
            onInfo.accept("");
        }
    }

    private void run() {
        if (project == null) {
            return;
        }
        if (query.getText().isBlank()) {
            onClear.run();
            return;
        }
        try {
            onResults.accept(search.search(query.getText(), project.id(), session.currentUser()));
        } catch (QuerySyntaxException ex) {
            showError(ex.getMessage());
        }
    }

    private void saveFilter() {
        if (project == null || query.getText().isBlank()) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Save filter");
        dialog.setHeaderText("Name of the filter");
        dialog.showAndWait().ifPresent(name -> {
            try {
                filters.save(name, query.getText(), project.id(), false, session.currentUser());
                reloadFilters();
                errorShown = false;
                onInfo.accept("Filter '" + name.trim() + "' saved");
            } catch (RuntimeException ex) {
                showError(ex.getMessage());
            }
        });
    }

    private void reloadFilters() {
        saved.setItems(FXCollections.observableArrayList(filters.visibleTo(session.currentUser(), project.id())));
    }

    @Override
    public void setProject(Project project) {
        this.project = project;
        query.clear();
        error.setText("");
        reloadFilters();
    }

    @Override
    public void clear() {
        project = null;
        query.clear();
        error.setText("");
        saved.setItems(FXCollections.observableArrayList());
    }
}
