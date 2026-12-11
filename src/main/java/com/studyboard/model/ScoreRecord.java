package com.studyboard.model;

import java.time.LocalDateTime;

/** Resultat d'une partie de quiz ; courseId = cours de l'historique concerne (0 si quiz de demonstration). */
public record ScoreRecord(int id, LocalDateTime date, String subject, int score, int total, int seconds, int courseId) {

    public ScoreRecord(int id, LocalDateTime date, String subject, int score, int total, int seconds) {
        this(id, date, subject, score, total, seconds, 0);
    }

    public double percent() {
        return total == 0 ? 0 : 100.0 * score / total;
    }
}
