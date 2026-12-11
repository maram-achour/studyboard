package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.SceneNavigator;
import com.studyboard.model.Course;
import com.studyboard.model.SampleData;
import com.studyboard.service.AiResult;
import com.studyboard.service.AiService;
import com.studyboard.service.OfflineAiService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class AiController {
    @FXML private TextArea courseArea;
    @FXML private TextField titleField;
    @FXML private TextField subjectField;
    @FXML private TabPane tabs;
    @FXML private VBox summaryBox;
    @FXML private VBox qcmBox;
    @FXML private Button generateButton;
    @FXML private Button saveButton;
    @FXML private Button startQuizButton;
    @FXML private Button pdfButton;
    @FXML private Button wordButton;
    @FXML private ProgressIndicator spinner;
    @FXML private Label sourceLabel;
    @FXML private Label savedLabel;

    private final AppState state = AppState.get();
    private AiResult lastResult;
    private Course savedCourse;

    @FXML
    private void initialize() {
        updateEngineLabel();
        generateButton.disableProperty().bind(courseArea.textProperty().isEmpty());
        spinner.setVisible(false);
        ViewBuilders.placeholder(summaryBox, "Colle un cours puis clique sur \"Generer\" : le resume apparaitra ici.");
        ViewBuilders.placeholder(qcmBox, "Les questions du QCM apparaitront ici.");
        // Les boutons d'enregistrement, d'export et de quiz ne servent qu'une fois un resultat disponible.
        for (Button b : new Button[]{saveButton, startQuizButton, pdfButton, wordButton}) {
            b.setDisable(true);
        }
    }

    @FXML
    private void onGenerate() {
        AiService service = state.getAiService();
        String text = courseArea.getText();
        // L'appel reseau se fait dans un thread de fond pour ne pas figer l'interface.
        Task<AiResult> task = new Task<>() {
            @Override
            protected AiResult call() throws Exception {
                try {
                    return service.generate(text);
                } catch (Exception e) {
                    // Repli sur le mode hors-ligne si l'API est injoignable.
                    AiResult fallback = new OfflineAiService().generate(text);
                    return new AiResult("[IA indisponible : " + e.getMessage() + "]\n" + fallback.summary(),
                            fallback.questions(), fallback.source());
                }
            }
        };
        spinner.visibleProperty().bind(task.runningProperty());
        generateButton.disableProperty().unbind();
        generateButton.disableProperty().bind(task.runningProperty());
        task.setOnSucceeded(e -> show(task.getValue()));
        task.setOnFailed(e -> {
            restoreGenerateButton();
            ViewBuilders.placeholder(summaryBox, "Erreur : " + task.getException().getMessage());
        });
        Thread thread = new Thread(task, "ai-call");
        thread.setDaemon(true);
        thread.start();
    }

    private void restoreGenerateButton() {
        generateButton.disableProperty().unbind();
        generateButton.disableProperty().bind(courseArea.textProperty().isEmpty());
    }

    private void show(AiResult result) {
        lastResult = result;
        savedCourse = null;
        savedLabel.setText("");
        restoreGenerateButton();

        ViewBuilders.fillSummary(summaryBox, result.summary());
        ViewBuilders.fillQcm(qcmBox, result.questions(), false);
        if (result.questions().isEmpty()) {
            ViewBuilders.placeholder(qcmBox, "Texte trop court pour generer un QCM.");
        }

        saveButton.setDisable(false);
        pdfButton.setDisable(false);
        wordButton.setDisable(false);
        startQuizButton.setDisable(result.questions().isEmpty());
        tabs.getSelectionModel().select(0);
    }

    private String subject() {
        return subjectField.getText().isBlank() ? "Cours" : subjectField.getText().trim();
    }

    private String title() {
        if (!titleField.getText().isBlank()) {
            return titleField.getText().trim();
        }
        return subject() + " - " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    /** Enregistre le cours dans l'historique (une seule fois par generation). */
    private Course ensureSaved() {
        if (savedCourse == null && lastResult != null) {
            savedCourse = state.addCourse(title(), subject(), courseArea.getText(), lastResult);
            savedLabel.setText("Enregistré dans l'historique.");
            saveButton.setDisable(true);
        }
        return savedCourse;
    }

    private void updateEngineLabel() {
        String name = state.getAiService().name();
        sourceLabel.setText(name.startsWith("Ollama")
                ? "Moteur : " + name
                : "Moteur : mode hors-ligne (simple). Clique sur « Connexion à Ollama » pour utiliser une IA locale.");
    }

    @FXML
    private void onSettings() {
        SettingsDialog.show(sourceLabel.getScene().getWindow());
        updateEngineLabel();
    }

    /** Remplit le formulaire avec un cours d'exemple pour tester l'application. */
    @FXML
    private void onExample() {
        titleField.setText(SampleData.EXAMPLE_TITLE);
        subjectField.setText(SampleData.EXAMPLE_SUBJECT);
        courseArea.setText(SampleData.EXAMPLE_TEXT);
    }

    @FXML
    private void onSave() {
        ensureSaved();
    }

    @FXML
    private void onExportPdf() {
        export(true);
    }

    @FXML
    private void onExportWord() {
        export(false);
    }

    private void export(boolean pdf) {
        if (lastResult != null) {
            ExportActions.export(summaryBox.getScene().getWindow(), pdf, "Resume du cours", subject(),
                    lastResult.summary(), lastResult.questions());
        }
    }

    @FXML
    private void onStartQuiz() {
        if (lastResult == null) {
            return;
        }
        Course course = ensureSaved();   // le score du quiz sera rattache au cours de l'historique
        state.setCurrentQuiz(lastResult.questions(), course.title(), course.id());
        SceneNavigator.showView("quiz");
    }
}
