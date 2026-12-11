package com.studyboard.service;

import com.studyboard.model.QuizQuestion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mode hors-ligne (sans cle d'API) : resume extractif par frequence de mots
 * et QCM "texte a trous". Permet de tester l'appli sans reseau.
 */
public class OfflineAiService implements AiService {
    private static final Pattern WORD = Pattern.compile("[\\p{L}]{5,}");
    private final Random random = new Random();

    @Override
    public String name() {
        return "Mode hors-ligne (heuristique locale)";
    }

    @Override
    public AiResult generate(String courseText) {
        String clean = courseText.replaceAll("\\s+", " ").trim();
        List<String> sentences = Arrays.stream(clean.split("(?<=[.!?])\\s+"))
                .filter(s -> s.length() > 25)
                .toList();
        if (sentences.isEmpty()) {
            return new AiResult("Texte trop court pour etre resume.", List.of(), name());
        }

        Map<String, Integer> freq = new HashMap<>();
        for (String w : words(clean)) {
            freq.merge(w, 1, Integer::sum);
        }

        // Les 3 phrases les plus riches en mots frequents, remises dans l'ordre du cours.
        List<String> best = new ArrayList<>(sentences);
        best.sort(Comparator.comparingDouble((String s) -> -score(s, freq)));
        Set<String> top = new LinkedHashSet<>(best.subList(0, Math.min(3, best.size())));
        StringBuilder summary = new StringBuilder();
        for (String s : sentences) {
            if (top.contains(s)) {
                summary.append("- ").append(s).append('\n');
            }
        }

        List<String> pool = freq.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .map(Map.Entry::getKey)
                .toList();

        List<QuizQuestion> questions = new ArrayList<>();
        for (String s : best) {
            if (questions.size() == 4) {
                break;
            }
            List<String> inSentence = words(s);
            if (inSentence.isEmpty()) {
                continue;
            }
            String keyword = inSentence.stream().max(Comparator.comparingInt(w -> freq.get(w))).get();
            List<String> options = new ArrayList<>();
            options.add(keyword);
            for (String candidate : pool) {
                if (options.size() == 4) {
                    break;
                }
                if (!options.contains(candidate)) {
                    options.add(candidate);
                }
            }
            if (options.size() < 2) {
                continue;
            }
            Collections.shuffle(options, random);
            String blank = s.replaceFirst("(?i)" + Pattern.quote(keyword), "_____");
            questions.add(new QuizQuestion("Complete la phrase : " + blank, options, options.indexOf(keyword)));
        }
        return new AiResult(summary.toString().trim(), questions, name());
    }

    private static List<String> words(String text) {
        List<String> result = new ArrayList<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            result.add(m.group().toLowerCase());
        }
        return result;
    }

    private static double score(String sentence, Map<String, Integer> freq) {
        List<String> ws = words(sentence);
        if (ws.isEmpty()) {
            return 0;
        }
        int sum = ws.stream().mapToInt(freq::get).sum();
        return sum / Math.sqrt(ws.size());
    }
}
