package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.service.OllamaAiService;
import com.studyboard.service.Settings;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.List;

/** Fenêtre « Connexion à Ollama » : activation, adresse du serveur, choix du modèle et test de connexion. */
final class SettingsDialog {
    private final Stage stage = new Stage();
    private final CheckBox enabled = new CheckBox("Utiliser Ollama pour générer les résumés et les QCM");
    private final TextField urlField = new TextField(Settings.ollamaUrl());
    private final ComboBox<String> modelBox = new ComboBox<>();
    private final Label status = new Label();
    private final Button refresh = new Button("Actualiser la liste");
    private final Button test = new Button("Tester la connexion");
    private final Button save = new Button("Enregistrer");
    private final Button close = new Button("Fermer");

    private SettingsDialog(Window owner) {
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Connexion à Ollama");

        Label title = new Label("Connexion à Ollama");
        title.getStyleClass().add("detail-title");
        Label help = new Label("Ollama fait tourner une IA sur ton ordinateur : gratuit, sans clé et sans internet. "
                + "Installe-le depuis ollama.com, puis télécharge un modèle avec la commande :  ollama pull llama3.2");
        help.setWrapText(true);
        help.getStyleClass().add("muted");

        enabled.setSelected(Settings.ollamaEnabled());
        modelBox.setEditable(true);
        modelBox.setMaxWidth(Double.MAX_VALUE);
        modelBox.getItems().add(Settings.ollamaModel());
        modelBox.setValue(Settings.ollamaModel());
        HBox.setHgrow(modelBox, Priority.ALWAYS);
        status.setWrapText(true);

        refresh.getStyleClass().add("secondary");
        test.getStyleClass().add("secondary");
        close.getStyleClass().add("secondary");
        for (Button b : new Button[]{refresh, test, save, close}) {
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        refresh.setOnAction(e -> loadModels());
        test.setOnAction(e -> testConnection());
        save.setOnAction(e -> save());
        close.setOnAction(e -> stage.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, test, spacer, save, close);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(10, title, help, enabled,
                sectionTitle("Adresse du serveur"), urlField,
                sectionTitle("Modèle"), new HBox(10, modelBox, refresh),
                hint("Conseil : llama3.2 (léger, rapide). Les modèles installés apparaissent dans la liste."),
                status, buttons);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("root-pane");
        stage.setScene(new Scene(root, 640, 500));
        stage.getScene().getStylesheets().setAll(owner.getScene().getStylesheets());
    }

    static void show(Window owner) {
        SettingsDialog dialog = new SettingsDialog(owner);
        dialog.loadModels();
        dialog.stage.showAndWait();
    }

    // ------------------------------------------------------------------ actions

    private String model() {
        String typed = modelBox.getEditor().getText();
        return typed == null || typed.isBlank() ? Settings.DEFAULT_MODEL : typed.trim();
    }

    private OllamaAiService service() {
        return new OllamaAiService(urlField.getText().trim(), model());
    }

    /** Interroge le serveur dans un thread de fond et remplit la liste des modèles installés. */
    private void loadModels() {
        setStatus("Recherche des modèles installés...", null);
        Task<List<String>> task = new Task<>() {
            @Override
            protected List<String> call() throws Exception {
                return service().listModels();
            }
        };
        task.setOnSucceeded(e -> {
            List<String> models = task.getValue();
            String current = model();
            modelBox.getItems().setAll(models);
            modelBox.setValue(models.contains(current) || models.isEmpty() ? current : models.get(0));
            setStatus(models.isEmpty()
                    ? "Ollama répond mais aucun modèle n'est installé : lance « ollama pull llama3.2 »."
                    : models.size() + " modèle(s) installé(s).", models.isEmpty() ? "feedback-bad" : "feedback-good");
        });
        task.setOnFailed(e -> setStatus(task.getException().getMessage(), "feedback-bad"));
        runInBackground(task, "ollama-models");
    }

    private void testConnection() {
        setStatus("Test en cours (le premier appel peut durer quelques secondes)...", null);
        test.setDisable(true);
        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return service().test();
            }
        };
        task.setOnSucceeded(e -> {
            test.setDisable(false);
            setStatus("Connexion réussie : le modèle répond « " + task.getValue() + " ».", "feedback-good");
        });
        task.setOnFailed(e -> {
            test.setDisable(false);
            setStatus(task.getException().getMessage(), "feedback-bad");
        });
        runInBackground(task, "ollama-test");
    }

    private void save() {
        Settings.saveOllama(enabled.isSelected(), urlField.getText(), model());
        AppState.get().refreshAiService();
        setStatus("Réglages enregistrés. L'assistant utilise : " + AppState.get().getAiService().name(), "feedback-good");
    }

    // ------------------------------------------------------------------ utilitaires

    private static void runInBackground(Task<?> task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    private static Label hint(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        return label;
    }

    private void setStatus(String text, String styleClass) {
        status.getStyleClass().removeAll("feedback-good", "feedback-bad");
        if (styleClass != null) {
            status.getStyleClass().add(styleClass);
        }
        status.setText(text);
    }
}
