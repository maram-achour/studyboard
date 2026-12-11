package com.studyboard.model;

import java.time.LocalDateTime;
import java.util.List;

/** Un cours enregistre dans l'historique : texte, resume genere, QCM et date. */
public record Course(int id, String title, String subject, String content, String summary,
                     List<QuizQuestion> questions, String source, LocalDateTime createdAt) {

    public Course withTitle(String newTitle) {
        return new Course(id, newTitle, subject, content, summary, questions, source, createdAt);
    }
}
