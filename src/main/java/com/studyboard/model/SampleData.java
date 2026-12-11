package com.studyboard.model;

import java.util.List;

/** Donnees de demonstration (quiz JavaFX integre, utilise quand aucun cours n'a ete colle). */
public final class SampleData {
    public static final String EXAMPLE_TITLE = "Chapitre 3 - Les collections en Java";
    public static final String EXAMPLE_SUBJECT = "Java";
    public static final String EXAMPLE_TEXT = """
            Les collections Java regroupent des objets dans des structures de données prêtes à l'emploi.
            L'interface List représente une liste ordonnée qui accepte les doublons ; ArrayList en est l'implémentation la plus utilisée.
            L'interface Set représente un ensemble sans doublons ; HashSet ne garantit pas l'ordre, alors que TreeSet trie les éléments.
            L'interface Map associe une clé à une valeur ; HashMap retrouve une valeur très rapidement grâce à sa clé.
            Une file (Queue) retire les éléments dans l'ordre d'arrivée, alors qu'une pile (Stack) retire d'abord le dernier élément ajouté.
            Les génériques, comme List<String>, vérifient les types à la compilation et évitent les conversions.
            La classe Collections propose des méthodes utiles : sort() trie une liste, reverse() l'inverse et max() renvoie le plus grand élément.
            Pour parcourir une collection, on utilise une boucle for-each ou un Iterator.
            """;

    private SampleData() {
    }

    public static List<QuizQuestion> demoQuiz() {
        return List.of(
                new QuizQuestion("Quel layout place les noeuds en grille lignes/colonnes ?",
                        List.of("VBox", "GridPane", "BorderPane", "StackPane"), 1),
                new QuizQuestion("Quelle zone de BorderPane est utilisee pour un menu de navigation lateral ?",
                        List.of("top", "bottom", "left", "center"), 2),
                new QuizQuestion("Quel mecanisme synchronise automatiquement deux valeurs JavaFX ?",
                        List.of("Le binding de proprietes", "La serialisation", "Le polling", "Le multithreading"), 0),
                new QuizQuestion("Quel fichier decrit l'interface en XML et s'edite avec Scene Builder ?",
                        List.of("CSS", "FXML", "POM", "JAR"), 1),
                new QuizQuestion("Quelle classe affiche un camembert ?",
                        List.of("LineChart", "BarChart", "PieChart", "AreaChart"), 2));
    }
}
