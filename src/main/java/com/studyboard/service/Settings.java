package com.studyboard.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Réglages de la connexion à Ollama, enregistrés dans le dossier personnel de l'utilisateur
 * (~/.studyboard/settings.properties). À défaut, l'adresse du serveur vient de la variable d'environnement OLLAMA_HOST.
 */
public final class Settings {
    public static final String DEFAULT_MODEL = "llama3.2";
    public static final String DEFAULT_URL = "http://localhost:11434";

    private static final Path FILE = Path.of(System.getProperty("user.home"), ".studyboard", "settings.properties");
    private static final Properties PROPS = new Properties();

    static {
        if (Files.exists(FILE)) {
            try (InputStream in = Files.newInputStream(FILE)) {
                PROPS.load(in);
            } catch (IOException ignored) {
                // réglages illisibles : on repart de zéro
            }
        }
    }

    private Settings() {
    }

    /** Ollama est-il utilisé pour générer les résumés et les QCM ? (non par défaut : mode hors-ligne) */
    public static boolean ollamaEnabled() {
        return Boolean.parseBoolean(PROPS.getProperty("ollama.enabled", "false"));
    }

    public static String ollamaUrl() {
        String stored = PROPS.getProperty("ollama.url", "").trim();
        if (!stored.isEmpty()) {
            return stored;
        }
        String host = System.getenv("OLLAMA_HOST");
        if (host == null || host.isBlank()) {
            return DEFAULT_URL;
        }
        return host.startsWith("http") ? host.trim() : "http://" + host.trim();
    }

    public static String ollamaModel() {
        String stored = PROPS.getProperty("ollama.model", "").trim();
        return stored.isEmpty() ? DEFAULT_MODEL : stored;
    }

    public static void saveOllama(boolean enabled, String url, String model) {
        PROPS.setProperty("ollama.enabled", String.valueOf(enabled));
        PROPS.setProperty("ollama.url", url == null || url.isBlank() ? DEFAULT_URL : url.trim());
        PROPS.setProperty("ollama.model", model == null || model.isBlank() ? DEFAULT_MODEL : model.trim());
        write();
    }

    private static void write() {
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                PROPS.store(out, "StudyBoard - réglages");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer les réglages : " + e.getMessage(), e);
        }
    }
}
