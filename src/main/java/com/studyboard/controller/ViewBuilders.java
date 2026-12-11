package com.studyboard.controller;

import com.studyboard.model.QuizQuestion;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;

/** Construit les blocs "resume" et "QCM" affiches a la fois par l'assistant IA et par l'historique. */
final class ViewBuilders {
    private ViewBuilders() {
    }

    static void placeholder(VBox box, String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        l.setWrapText(true);
        box.getChildren().setAll(l);
    }

    /** Un bloc par ligne / puce du resume. */
    static void fillSummary(VBox box, String summary) {
        box.getChildren().clear();
        for (String line : summary.split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            Label l = new Label(line.startsWith("- ") ? line.substring(2) : line);
            l.setWrapText(true);
            VBox bullet = new VBox(l);
            bullet.getStyleClass().add("summary-bullet");
            box.getChildren().add(bullet);
        }
        if (box.getChildren().isEmpty()) {
            placeholder(box, "Aucun resume.");
        }
    }

    /** Une carte par question, avec ses propositions A, B, C... (la bonne reponse est en vert). */
    static void fillQcm(VBox box, List<QuizQuestion> questions, boolean showAnswers) {
        box.getChildren().clear();
        int i = 1;
        for (QuizQuestion q : questions) {
            Label question = new Label(i++ + ". " + q.question());
            question.setWrapText(true);
            question.getStyleClass().add("qcm-question");
            VBox card = new VBox(6, question);
            card.getStyleClass().add("qcm-card");
            for (int k = 0; k < q.options().size(); k++) {
                Label option = new Label((char) ('A' + k) + ")  " + q.options().get(k));
                option.setWrapText(true);
                option.getStyleClass().add("qcm-option");
                if (showAnswers && k == q.answerIndex()) {
                    option.getStyleClass().add("qcm-answer");
                }
                card.getChildren().add(option);
            }
            box.getChildren().add(card);
        }
        if (questions.isEmpty()) {
            placeholder(box, "Pas de QCM pour ce cours.");
        }
    }
}
