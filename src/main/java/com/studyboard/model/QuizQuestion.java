package com.studyboard.model;

import java.util.List;

/** Une question de QCM : enonce, propositions et index de la bonne reponse. */
public record QuizQuestion(String question, List<String> options, int answerIndex) {
}
