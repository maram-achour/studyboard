package com.studyboard.service;

/** Service qui transforme un cours en resume + QCM. Plusieurs implementations possibles (Strategy). */
public interface AiService {
    AiResult generate(String courseText) throws Exception;

    String name();
}
