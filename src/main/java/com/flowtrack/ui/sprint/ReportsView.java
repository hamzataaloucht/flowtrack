package com.flowtrack.ui.sprint;

import com.flowtrack.api.IssueService;
import com.flowtrack.api.Project;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import com.flowtrack.report.BurndownReport;
import com.flowtrack.report.LeadTimeReport;
import com.flowtrack.report.SprintProgressReport;
import com.flowtrack.report.VelocityReport;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

// Velocity of the closed sprints, progress of the open ones, and the burndown of the active sprint.
public final class ReportsView extends VBox {

    private final SprintService sprints;
    private final VelocityReport velocity;
    private final SprintProgressReport progress;
    private final BurndownReport burndown;
    private final LeadTimeReport leadTime;
    private final Label leadTimes = new Label();
    private final BarChart<String, Number> velocityChart = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final LineChart<String, Number> burndownChart = new LineChart<>(new CategoryAxis(), new NumberAxis());
    private final Label average = new Label();
    private final ListView<String> progressList = new ListView<>();

    public ReportsView(SprintService sprints, IssueService issues, Clock clock) {
        this.sprints = sprints;
        this.velocity = new VelocityReport(sprints, issues);
        this.progress = new SprintProgressReport(sprints, issues);
        this.burndown = new BurndownReport(sprints, issues, clock);
        this.leadTime = new LeadTimeReport(issues);

        velocityChart.setTitle("Velocity");
        velocityChart.setAnimated(false);
        burndownChart.setTitle("Burndown of the active sprint");
        burndownChart.setAnimated(false);
        burndownChart.setCreateSymbols(false);
        progressList.setPrefHeight(120);

        HBox charts = new HBox(10, velocityChart, burndownChart);
        HBox.setHgrow(velocityChart, Priority.ALWAYS);
        HBox.setHgrow(burndownChart, Priority.ALWAYS);
        setSpacing(8);
        setPadding(new Insets(8));
        getChildren().addAll(charts, average, leadTimes, new Label("Sprints in progress"), progressList);
    }

    public void showProject(Project project) {
        velocityChart.getData().clear();
        burndownChart.getData().clear();
        progressList.getItems().clear();
        average.setText("");
        leadTimes.setText("");
        if (project == null) {
            return;
        }

        List<VelocityReport.Row> rows = velocity.generate(project.id());
        XYChart.Series<String, Number> committed = new XYChart.Series<>();
        committed.setName("Committed");
        XYChart.Series<String, Number> completed = new XYChart.Series<>();
        completed.setName("Completed");
        for (VelocityReport.Row r : rows) {
            committed.getData().add(new XYChart.Data<>(r.sprint(), r.committed()));
            completed.getData().add(new XYChart.Data<>(r.sprint(), r.completed()));
        }
        velocityChart.getData().add(committed);
        velocityChart.getData().add(completed);
        average.setText(rows.isEmpty() ? "No closed sprint yet"
                : String.format("Average velocity: %.1f points per sprint", VelocityReport.averageVelocity(rows)));

        List<LeadTimeReport.Row> lead = leadTime.generate(project.id());
        leadTimes.setText(lead.isEmpty() ? "Lead time: no resolved issue yet"
                : String.format("Lead time: %.1f days on average", leadTime.overallAverage(project.id()))
                + lead.stream().map(r -> String.format("  ·  %s %.1f d (%d)", r.type().label(), r.averageDays(), r.resolved()))
                        .reduce("", String::concat));

        progressList.setItems(FXCollections.observableArrayList(progress.generate(project.id()).stream()
                .map(r -> r.sprint() + " · " + r.donePoints() + " / " + r.totalPoints() + " pts done ("
                        + r.percentDone() + "%) · " + r.openIssues() + " open")
                .toList()));

        Optional<Sprint> active = sprints.activeSprint(project.id());
        if (active.isPresent()) {
            XYChart.Series<String, Number> ideal = new XYChart.Series<>();
            ideal.setName("Ideal");
            XYChart.Series<String, Number> remaining = new XYChart.Series<>();
            remaining.setName("Remaining");
            for (BurndownReport.Point p : burndown.forSprint(active.get().id())) {
                String day = p.day().getDayOfMonth() + "/" + p.day().getMonthValue();
                ideal.getData().add(new XYChart.Data<>(day, p.ideal()));
                if (p.remaining() != null) {
                    remaining.getData().add(new XYChart.Data<>(day, p.remaining()));
                }
            }
            burndownChart.getData().add(ideal);
            burndownChart.getData().add(remaining);
            burndownChart.setTitle("Burndown of " + active.get().name());
        } else {
            burndownChart.setTitle("No active sprint");
        }
    }
}
