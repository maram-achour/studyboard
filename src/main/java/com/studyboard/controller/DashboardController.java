package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.model.Course;
import com.studyboard.model.ScoreRecord;
import com.studyboard.model.StudyTask;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class DashboardController {
    @FXML private PieChart pieChart;
    @FXML private LineChart<String, Number> lineChart;
    @FXML private BarChart<String, Number> subjectChart;
    @FXML private ProgressBar progressBar;
    @FXML private Label progressLabel;
    @FXML private ListView<String> upcoming;
    @FXML private Label kpiCourses;
    @FXML private Label kpiQuizzes;
    @FXML private Label kpiBest;
    @FXML private Label kpiStreak;

    private final AppState state = AppState.get();

    @FXML
    private void initialize() {
        pieChart.setAnimated(false);
        lineChart.setAnimated(false);
        subjectChart.setAnimated(false);
        // Les graphiques se redessinent des que les taches, les scores ou les cours changent.
        state.getTasks().addListener((javafx.beans.InvalidationListener) o -> refresh());
        state.getScores().addListener((javafx.beans.InvalidationListener) o -> refresh());
        state.getCourses().addListener((javafx.beans.InvalidationListener) o -> refresh());
        refresh();
    }

    private void refresh() {
        refreshKpis();
        refreshTasks();
        refreshScores();
    }

    private void refreshKpis() {
        List<ScoreRecord> scores = state.getScores();
        kpiCourses.setText(String.valueOf(state.getCourses().size()));
        kpiQuizzes.setText(String.valueOf(scores.size()));
        double best = scores.stream().mapToDouble(ScoreRecord::percent).max().orElse(-1);
        kpiBest.setText(best < 0 ? "-" : Math.round(best) + " %");
        kpiStreak.setText(String.valueOf(streak()));
    }

    /** Serie de jours d'affilee avec une activite (cours enregistre ou quiz joue), jusqu'a aujourd'hui ou hier. */
    private int streak() {
        Set<LocalDate> days = new HashSet<>();
        state.getScores().forEach(s -> days.add(s.date().toLocalDate()));
        state.getCourses().forEach(c -> days.add(c.createdAt().toLocalDate()));
        LocalDate day = LocalDate.now();
        if (!days.contains(day)) {
            day = day.minusDays(1);
        }
        int count = 0;
        while (days.contains(day)) {
            count++;
            day = day.minusDays(1);
        }
        return count;
    }

    private void refreshTasks() {
        List<StudyTask> tasks = state.getTasks();
        long done = tasks.stream().filter(StudyTask::isDone).count();
        long todo = tasks.size() - done;

        pieChart.setData(FXCollections.observableArrayList(
                new PieChart.Data("Terminées (" + done + ")", done),
                new PieChart.Data("À faire (" + todo + ")", todo)));

        double ratio = tasks.isEmpty() ? 0 : (double) done / tasks.size();
        progressBar.setProgress(ratio);
        progressLabel.setText(Math.round(ratio * 100) + " % des tâches terminées");

        upcoming.setItems(FXCollections.observableArrayList(tasks.stream()
                .filter(t -> !t.isDone())
                .map(t -> t.getTitle() + (t.getSubject() == null || t.getSubject().isBlank() ? "" : "  (" + t.getSubject() + ")"))
                .toList()));
        upcoming.setPlaceholder(new Label("Rien à faire : bravo !"));
    }

    private void refreshScores() {
        // Courbe : tous les quiz dans l'ordre
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Score (%)");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM HH:mm");
        for (ScoreRecord r : state.getScores()) {
            series.getData().add(new XYChart.Data<>(r.date().format(fmt), r.percent()));
        }
        lineChart.getData().setAll(List.of(series));

        // Histogramme : score moyen par matiere (la matiere du cours si le quiz vient de l'historique)
        Map<Integer, String> subjectByCourse = state.getCourses().stream()
                .collect(Collectors.toMap(Course::id, Course::subject, (a, b) -> a));
        Map<String, List<Double>> bySubject = new LinkedHashMap<>();
        for (ScoreRecord r : state.getScores()) {
            String subject = subjectByCourse.getOrDefault(r.courseId(), r.subject());
            bySubject.computeIfAbsent(subject == null ? "?" : subject, k -> new java.util.ArrayList<>()).add(r.percent());
        }
        XYChart.Series<String, Number> bars = new XYChart.Series<>();
        bySubject.forEach((subject, values) ->
                bars.getData().add(new XYChart.Data<>(subject, values.stream().mapToDouble(Double::doubleValue).average().orElse(0))));
        subjectChart.getData().setAll(List.of(bars));
    }
}
