package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.SceneNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;

public class MainController {
    @FXML private StackPane contentHost;
    @FXML private Label pageTitle;
    @FXML private Label greeting;
    @FXML private Label avatar;
    @FXML private ToggleButton themeToggle;
    @FXML private ToggleButton navTasks;
    @FXML private ToggleButton navDashboard;
    @FXML private ToggleButton navAi;
    @FXML private ToggleButton navHistory;
    @FXML private ToggleButton navQuiz;

    @FXML
    private void initialize() {
        AppState state = AppState.get();
        greeting.textProperty().bind(state.userNameProperty().map(n -> "Bonjour, " + n));
        avatar.textProperty().bind(state.userNameProperty().map(n -> n.isBlank() ? "?" : n.substring(0, 1).toUpperCase()));
        // Binding bidirectionnel : le bouton et le theme restent synchronises.
        themeToggle.selectedProperty().bindBidirectional(state.darkProperty());

        // Le menu se comporte comme des onglets : un seul bouton actif, jamais zero.
        ToggleGroup nav = new ToggleGroup();
        for (ToggleButton b : new ToggleButton[]{navTasks, navDashboard, navAi, navHistory, navQuiz}) {
            b.setToggleGroup(nav);
        }
        nav.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            }
        });
        navTasks.setSelected(true);

        SceneNavigator.setContentHost(contentHost);
        SceneNavigator.setNavigationListener(this::highlight);
        SceneNavigator.showView("tasks");
    }

    /** Appele a chaque changement de vue (menu ou bouton "Lancer le quiz") : surligne le bouton et change le titre. */
    private void highlight(String view) {
        switch (view) {
            case "tasks" -> { navTasks.setSelected(true); pageTitle.setText("Tâches"); }
            case "dashboard" -> { navDashboard.setSelected(true); pageTitle.setText("Tableau de bord"); }
            case "ai" -> { navAi.setSelected(true); pageTitle.setText("Assistant IA"); }
            case "history" -> { navHistory.setSelected(true); pageTitle.setText("Historique"); }
            case "quiz" -> { navQuiz.setSelected(true); pageTitle.setText("Mode quiz"); }
            default -> { }
        }
    }

    @FXML private void showTasks() { SceneNavigator.showView("tasks"); }
    @FXML private void showDashboard() { SceneNavigator.showView("dashboard"); }
    @FXML private void showAi() { SceneNavigator.showView("ai"); }
    @FXML private void showHistory() { SceneNavigator.showView("history"); }
    @FXML private void showQuiz() { SceneNavigator.showView("quiz"); }
}
