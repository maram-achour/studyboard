package com.studyboard.service;

import com.studyboard.model.QuizQuestion;

import java.util.List;

public record AiResult(String summary, List<QuizQuestion> questions, String source) {
}
