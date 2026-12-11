package com.studyboard.service;

/** Choisit l'implémentation : Ollama si l'utilisateur l'a activé dans les réglages, sinon le mode hors-ligne. */
public final class AiServiceFactory {
    private AiServiceFactory() {
    }

    public static AiService create() {
        if (Settings.ollamaEnabled()) {
            return new OllamaAiService(Settings.ollamaUrl(), Settings.ollamaModel());
        }
        return new OfflineAiService();
    }
}
