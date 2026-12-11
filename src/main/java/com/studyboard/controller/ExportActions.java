package com.studyboard.controller;

import com.studyboard.export.SummaryExporter;
import com.studyboard.model.QuizQuestion;
import javafx.scene.control.Alert;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Boite de dialogue d'export (PDF ou Word) partagee par l'assistant IA et l'historique. */
final class ExportActions {
    private ExportActions() {
    }

    static void export(Window owner, boolean pdf, String title, String subject, String summary,
                       List<QuizQuestion> questions) {
        String label = pdf ? "PDF" : "Word";
        String extension = pdf ? ".pdf" : ".docx";
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter le resume en " + label);
        chooser.setInitialFileName("Resume_" + subject.replaceAll("[^\\p{L}\\p{N}]+", "_") + extension);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier " + label, "*" + extension));
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return;
        }
        Path path = file.toPath();
        try {
            if (pdf) {
                SummaryExporter.exportPdf(path, title, subject, summary, questions);
            } else {
                SummaryExporter.exportDocx(path, title, subject, summary, questions);
            }
            new Alert(Alert.AlertType.INFORMATION, "Fichier enregistre :\n" + path).showAndWait();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Export impossible : " + e.getMessage()).showAndWait();
        }
    }
}
