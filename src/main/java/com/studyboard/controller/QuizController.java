package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.model.QuizQuestion;
import com.studyboard.model.ScoreRecord;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.util.List;

public class QuizController {
    @FXML private Label titleLabel;
    @FXML private Label timerLabel;
    @FXML private Label scoreLabel;
    @FXML private Label stepLabel;
    @FXML private Label questionLabel;
    @FXML private Label bigScore;
    @FXML private Label feedbackLabel;
    @FXML private ProgressBar progressBar;
    @FXML private VBox optionsBox;
    @FXML private Button actionButton;

    private final AppState state = AppState.get();
    private final ToggleGroup group = new ToggleGroup();
    private final Timeline clock = new Timeline();

    private List<QuizQuestion> questions;
    private int index;
    private int score;
    private int seconds;
    private boolean answered;
    private boolean finished;

    @FXML
    private void initialize() {
        clock.getKeyFrames().add(new KeyFrame(Duration.seconds(1), e -> {
            seconds++;
            timerLabel.setText(String.format("Temps %02d:%02d", seconds / 60, seconds % 60));
        }));
        clock.setCycleCount(Timeline.INDEFINITE);
        start();
    }

    private void start() {
        questions = state.getCurrentQuiz();
        titleLabel.setText("Quiz : " + state.getCurrentQuizSubject());
        index = 0;
        score = 0;
        seconds = 0;
        finished = false;
        bigScore.setVisible(false);
        bigScore.setManaged(false);
        questionLabel.setVisible(true);
        timerLabel.setText("Temps 00:00");
        clock.playFromStart();
        showQuestion();
    }

    private void showQuestion() {
        answered = false;
        QuizQuestion q = questions.get(index);
        stepLabel.setText("Question " + (index + 1) + " sur " + questions.size());
        progressBar.setProgress((double) index / questions.size());
        questionLabel.setText(q.question());
        scoreLabel.setText("Score " + score);
        setFeedback("", null);
        optionsBox.getChildren().clear();
        group.getToggles().clear();
        for (int i = 0; i < q.options().size(); i++) {
            ToggleButton option = new ToggleButton((char) ('A' + i) + "   " + q.options().get(i));
            option.getStyleClass().add("option");
            option.setMaxWidth(Double.MAX_VALUE);
            option.setWrapText(true);
            option.setUserData(i);
            option.setToggleGroup(group);
            optionsBox.getChildren().add(option);
        }
        actionButton.setText("Valider");
    }

    @FXML
    private void onAction() {
        if (finished) {
            start();
            return;
        }
        if (!answered) {
            validate();
        } else if (index < questions.size() - 1) {
            index++;
            showQuestion();
        } else {
            finish();
        }
    }

    private void validate() {
        Toggle selected = group.getSelectedToggle();
        if (selected == null) {
            setFeedback("Choisis une reponse avant de valider.", "feedback-bad");
            return;
        }
        QuizQuestion q = questions.get(index);
        int chosen = (int) selected.getUserData();
        boolean ok = chosen == q.answerIndex();
        if (ok) {
            score++;
            setFeedback("Bonne reponse !", "feedback-good");
        } else {
            setFeedback("Faux. Bonne reponse : " + q.options().get(q.answerIndex()), "feedback-bad");
        }
        // Coloration : vert pour la bonne reponse, rouge pour le mauvais choix ; plus de modification possible.
        for (int i = 0; i < optionsBox.getChildren().size(); i++) {
            ToggleButton b = (ToggleButton) optionsBox.getChildren().get(i);
            b.setMouseTransparent(true);
            if (i == q.answerIndex()) {
                b.getStyleClass().add("correct");
            } else if (i == chosen) {
                b.getStyleClass().add("wrong");
            }
        }
        scoreLabel.setText("Score " + score);
        answered = true;
        actionButton.setText(index == questions.size() - 1 ? "Terminer" : "Question suivante");
    }

    private void setFeedback(String text, String styleClass) {
        feedbackLabel.getStyleClass().removeAll("feedback-good", "feedback-bad");
        if (styleClass != null) {
            feedbackLabel.getStyleClass().add(styleClass);
        }
        feedbackLabel.setText(text);
    }

    private void finish() {
        clock.stop();
        finished = true;
        int courseId = state.getCurrentCourseId();
        double previousBest = state.bestPercent(courseId);   // -1 si le quiz n'a jamais ete joue
        double percent = 100.0 * score / questions.size();
        state.addScore(new ScoreRecord(0, LocalDateTime.now(), state.getCurrentQuizSubject(),
                score, questions.size(), seconds, courseId));
        String record = courseId == 0 ? ""
                : previousBest < 0 ? "  Premier essai enregistre !"
                : percent > previousBest ? "  Nouveau record !"
                : "  Record : " + Math.round(previousBest) + " %";
        optionsBox.getChildren().clear();
        progressBar.setProgress(1);
        stepLabel.setText("Quiz termine");
        questionLabel.setText(score * 2 >= questions.size() ? "Bravo, bon travail !" : "Continue, tu vas y arriver !");
        bigScore.setText(score + " / " + questions.size());
        bigScore.setManaged(true);
        bigScore.setVisible(true);
        setFeedback("Temps : " + String.format("%02d:%02d", seconds / 60, seconds % 60)
                + " - resultat enregistre (voir le tableau de bord)." + record, null);
        actionButton.setText("Rejouer");
    }
}
