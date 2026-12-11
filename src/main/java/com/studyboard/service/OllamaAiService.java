package com.studyboard.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.studyboard.model.QuizQuestion;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Génère le résumé et le QCM avec un modèle local servi par Ollama (https://ollama.com).
 * Appels HTTP vers l'API REST d'Ollama : gratuit, sans clé et sans connexion internet.
 */
public class OllamaAiService implements AiService {
    /** Au-delà, le cours est tronqué pour rester dans la fenêtre de contexte du modèle. */
    private static final int MAX_COURSE_CHARS = 6_000;

    private final String baseUrl;
    private final String model;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public OllamaAiService(String baseUrl, String model) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.model = model;
    }

    @Override
    public String name() {
        return "Ollama (" + model + ")";
    }

    // ------------------------------------------------------------------ API publique

    /** Noms des modèles installés (GET /api/tags) ; sert aussi à vérifier que le serveur répond. */
    public List<String> listModels() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/tags"))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        HttpResponse<String> response = send(request);
        List<String> names = new ArrayList<>();
        JsonArray models = JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("models");
        if (models != null) {
            models.forEach(m -> names.add(m.getAsJsonObject().get("name").getAsString()));
        }
        return names;
    }

    /** Petit appel pour vérifier que le modèle répond ; renvoie sa réponse. */
    public String test() throws IOException, InterruptedException {
        return chat("Réponds uniquement par le mot : OK", null, 20, Duration.ofSeconds(120)).trim();
    }

    @Override
    public AiResult generate(String courseText) throws IOException, InterruptedException {
        String course = courseText.length() > MAX_COURSE_CHARS ? courseText.substring(0, MAX_COURSE_CHARS) : courseText;
        String prompt = """
                À partir du cours ci-dessous, produis en français :
                1. "summary" : un résumé de 5 à 7 puces, chaque puce commençant par "- " et séparée par un retour à la ligne ;
                2. "questions" : exactement 5 questions de QCM, chacune avec "question", "options" (4 propositions) et
                   "answer" (le numéro de la bonne proposition : 0, 1, 2 ou 3). Une seule bonne réponse, à des places variées.
                Réponds uniquement avec un objet JSON valide.

                COURS :
                """ + course;
        return parse(chat(prompt, responseSchema(), 2000, Duration.ofSeconds(240)));
    }

    // ------------------------------------------------------------------ appels HTTP

    /** Envoie un message à /api/chat et renvoie le texte de la réponse. */
    private String chat(String prompt, JsonElement format, int maxTokens, Duration timeout)
            throws IOException, InterruptedException {
        try {
            return readContent(post(prompt, format, maxTokens, timeout));
        } catch (HttpStatusException refused) {
            if (refused.status != 400 || format == null || !format.isJsonObject()) {
                throw refused;
            }
            // Les anciennes versions d'Ollama n'acceptent pas un schéma JSON : on se contente du mode "json".
            return readContent(post(prompt, new JsonPrimitive("json"), maxTokens, timeout));
        }
    }

    private HttpResponse<String> post(String prompt, JsonElement format, int maxTokens, Duration timeout)
            throws IOException, InterruptedException {
        JsonObject message = new JsonObject();
        message.addProperty("role", "user");
        message.addProperty("content", prompt);
        JsonArray messages = new JsonArray();
        messages.add(message);

        JsonObject options = new JsonObject();
        options.addProperty("temperature", 0.3);
        options.addProperty("num_predict", maxTokens);
        options.addProperty("num_ctx", 4096);

        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("stream", false);
        body.add("messages", messages);
        body.add("options", options);
        if (format != null) {
            body.add("format", format);
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat"))
                .timeout(timeout)
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        return send(request);
    }

    private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (java.net.ConnectException e) {
            throw new IOException("Ollama ne répond pas sur " + baseUrl
                    + ". Vérifie qu'Ollama est lancé (icône dans la barre des tâches ou commande « ollama serve »).", e);
        }
        if (response.statusCode() != 200) {
            throw new HttpStatusException(response.statusCode(), friendlyError(response.statusCode(), response.body()));
        }
        return response;
    }

    private static String readContent(HttpResponse<String> response) {
        JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
        return root.getAsJsonObject("message").get("content").getAsString();
    }

    private String friendlyError(int status, String body) {
        String detail = "";
        try {
            JsonElement error = JsonParser.parseString(body).getAsJsonObject().get("error");
            if (error != null) {
                detail = " : " + error.getAsString();
            }
        } catch (RuntimeException ignored) {
            // corps de réponse non JSON
        }
        if (status == 404) {
            return "Modèle « " + model + " » introuvable. Installe-le avec la commande : ollama pull " + model + detail;
        }
        return "Erreur d'Ollama (HTTP " + status + ")" + detail;
    }

    // ------------------------------------------------------------------ format de la réponse

    /** Réponse HTTP d'erreur d'Ollama (le code permet de décider d'un nouvel essai). */
    private static final class HttpStatusException extends IllegalStateException {
        private static final long serialVersionUID = 1L;
        private final int status;

        HttpStatusException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    /** Schéma JSON demandé à Ollama : la réponse respecte alors la structure attendue. */
    private static JsonObject responseSchema() {
        return JsonParser.parseString("""
                {"type": "object",
                 "properties": {
                   "summary": {"type": "string"},
                   "questions": {"type": "array", "items": {"type": "object",
                     "properties": {
                       "question": {"type": "string"},
                       "options": {"type": "array", "items": {"type": "string"}},
                       "answer": {"type": "integer"}},
                     "required": ["question", "options", "answer"]}}},
                 "required": ["summary", "questions"]}""").getAsJsonObject();
    }

    /** Lit la réponse du modèle en restant tolérant : les petits modèles ne respectent pas toujours le format. */
    private AiResult parse(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("Réponse du modèle illisible : essaie un autre modèle.");
        }
        JsonObject json = JsonParser.parseString(text.substring(start, end + 1)).getAsJsonObject();

        String summary = readSummary(json.get("summary"));
        List<QuizQuestion> questions = new ArrayList<>();
        JsonElement list = json.get("questions");
        if (list != null && list.isJsonArray()) {
            for (JsonElement e : list.getAsJsonArray()) {
                QuizQuestion q = readQuestion(e);
                if (q != null) {
                    questions.add(q);
                }
            }
        }
        if (summary.isBlank() && questions.isEmpty()) {
            throw new IllegalStateException("Le modèle n'a rien produit d'exploitable : essaie un autre modèle.");
        }
        return new AiResult(summary, questions, name());
    }

    private static String readSummary(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return "";
        }
        if (element.isJsonArray()) {
            List<String> lines = new ArrayList<>();
            element.getAsJsonArray().forEach(e -> {
                String line = e.getAsString().trim();
                lines.add(line.startsWith("-") ? line : "- " + line);
            });
            return String.join("\n", lines);
        }
        return element.getAsString().trim();
    }

    private static QuizQuestion readQuestion(JsonElement element) {
        if (!element.isJsonObject()) {
            return null;
        }
        JsonObject q = element.getAsJsonObject();
        if (!q.has("question") || !q.has("options") || !q.get("options").isJsonArray()) {
            return null;
        }
        List<String> options = new ArrayList<>();
        q.getAsJsonArray("options").forEach(o -> options.add(o.isJsonPrimitive() ? o.getAsString() : o.toString()));
        if (options.size() < 2) {
            return null;
        }
        int answer = readAnswer(q.get("answer"), options);
        return new QuizQuestion(q.get("question").getAsString(), options, answer);
    }

    /** La bonne réponse peut arriver sous forme de numéro, de lettre (A, B...) ou de texte de la proposition. */
    private static int readAnswer(JsonElement element, List<String> options) {
        if (element == null || element.isJsonNull()) {
            return 0;
        }
        String raw = element.getAsString().trim();
        int index;
        if (raw.matches("\\d+")) {
            index = Integer.parseInt(raw);
        } else if (raw.matches("(?i)[A-D]")) {
            index = Character.toUpperCase(raw.charAt(0)) - 'A';
        } else {
            index = options.indexOf(raw);
        }
        return Math.max(0, Math.min(index, options.size() - 1));
    }
}
