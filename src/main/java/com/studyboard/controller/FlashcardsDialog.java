package com.studyboard.controller;

import com.studyboard.model.Course;
import com.studyboard.model.QuizQuestion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Cartes de revision (flashcards) : on voit la question, on devine, on retourne la carte, puis on indique
 * "Je savais" ou "A revoir". Les cartes a revoir peuvent etre rejouees jusqu'a tout maitriser.
 */
final class FlashcardsDialog {
    private final List<QuizQuestion> deck;
    private final List<QuizQuestion> toReview = new ArrayList<>();
    private final int total;
    private int index;
    private int known;
    private boolean revealed;

    private final Stage stage = new Stage();
    private final Label counter = new Label();
    private final ProgressBar progress = new ProgressBar(0);
    private final Label face = new Label();
    private final Label back = new Label();
    private final Button revealButton = new Button("Retourner la carte");
    private final Button knewButton = new Button("Je savais");
    private final Button reviewButton = new Button("A revoir");
    private final Button replayButton = new Button("Rejouer les cartes a revoir");
    private final Button closeButton = new Button("Fermer");

    private FlashcardsDialog(Course course, List<QuizQuestion> cards) {
        this.deck = new ArrayList<>(cards);
        this.total = cards.size();
        Collections.shuffle(deck);

        counter.getStyleClass().add("muted");
        progress.setMaxWidth(Double.MAX_VALUE);
        face.getStyleClass().add("flash-question");
        face.setWrapText(true);
        back.getStyleClass().add("flash-answer");
        back.setWrapText(true);
        VBox card = new VBox(18, face, back);
        card.getStyleClass().add("flash-card");
        card.setAlignment(Pos.CENTER);
        VBox.setVgrow(card, Priority.ALWAYS);

        knewButton.getStyleClass().add("good");
        reviewButton.getStyleClass().add("danger");
        closeButton.getStyleClass().add("secondary");
        replayButton.getStyleClass().add("secondary");

        for (Button b : new Button[]{revealButton, knewButton, reviewButton, replayButton, closeButton}) {
            b.managedProperty().bind(b.visibleProperty());   // un bouton masque ne prend pas de place
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        revealButton.setOnAction(e -> reveal());
        knewButton.setOnAction(e -> answer(true));
        reviewButton.setOnAction(e -> answer(false));
        replayButton.setOnAction(e -> replay());
        closeButton.setOnAction(e -> stage.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, replayButton, closeButton, spacer, revealButton, reviewButton, knewButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(14, counter, progress, card, buttons);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("root-pane");

        stage.setTitle("Cartes de revision : " + course.title());
        stage.setScene(new Scene(root, 640, 440));
        stage.initModality(Modality.WINDOW_MODAL);
        showCard();
    }

    static void show(Window owner, Course course) {
        if (course.questions().isEmpty()) {
            return;
        }
        FlashcardsDialog dialog = new FlashcardsDialog(course, course.questions());
        dialog.stage.initOwner(owner);
        // meme theme (clair ou sombre) que la fenetre principale
        dialog.stage.getScene().getStylesheets().setAll(owner.getScene().getStylesheets());
        dialog.stage.show();
    }

    private void showCard() {
        QuizQuestion q = deck.get(index);
        revealed = false;
        counter.setText("Carte " + (index + 1) + " sur " + deck.size() + "   -   maitrisees : " + known);
        progress.setProgress((double) index / deck.size());
        face.setText(q.question());
        back.setText("");
        back.setVisible(false);
        back.setManaged(false);
        revealButton.setVisible(true);
        knewButton.setVisible(false);
        reviewButton.setVisible(false);
        replayButton.setVisible(false);
        closeButton.setVisible(true);
    }

    private void reveal() {
        QuizQuestion q = deck.get(index);
        revealed = true;
        back.setText("Reponse : " + q.options().get(q.answerIndex()));
        back.setVisible(true);
        back.setManaged(true);
        revealButton.setVisible(false);
        knewButton.setVisible(true);
        reviewButton.setVisible(true);
    }

    private void answer(boolean knew) {
        if (!revealed) {
            return;
        }
        if (knew) {
            known++;
        } else {
            toReview.add(deck.get(index));
        }
        index++;
        if (index < deck.size()) {
            showCard();
        } else {
            finish();
        }
    }

    private void finish() {
        progress.setProgress(1);
        counter.setText("Termine : " + known + " carte(s) maitrisee(s) sur " + deck.size());
        face.setText(toReview.isEmpty() ? "Bravo, tout est maitrise !" : toReview.size() + " carte(s) a revoir.");
        back.setText(toReview.isEmpty() ? "" : "Rejoue-les jusqu'a tout maitriser.");
        back.setVisible(!toReview.isEmpty());
        back.setManaged(!toReview.isEmpty());
        revealButton.setVisible(false);
        knewButton.setVisible(false);
        reviewButton.setVisible(false);
        replayButton.setVisible(!toReview.isEmpty());
    }

    private void replay() {
        deck.clear();
        deck.addAll(toReview);
        toReview.clear();
        Collections.shuffle(deck);
        index = 0;
        known = 0;
        showCard();
    }
}
