# StudyBoard

Gestionnaire d'etudes avec assistant IA (JavaFX 21, Java 17+).

## Lancer

Sans Maven (Windows) : double-cliquer sur `run.bat` (prerequis : JDK 17 ou plus).

Avec Maven :

```bash
mvn javafx:run
```

Ou ouvrir le dossier dans IntelliJ / Eclipse (projet Maven) et lancer `com.studyboard.StudyBoardApp`.

## Fonctionnalités

| Écran | Ce qu'il fait |
|---|---|
| Tâches | liste de tâches (devoir, révision, autre) avec filtres Toutes / À faire / Terminées, avancement, tâches terminées barrées |
| Tableau de bord | indicateurs (cours, quiz, meilleur score, série de jours), avancement des tâches, évolution des scores, score moyen par matière |
| Assistant IA | colle un cours (ou clique sur « Cours d'exemple ») : résumé + QCM ; enregistrement dans l'historique ; export PDF / Word ; **connexion à Ollama** |
| Historique | tous les cours enregistrés : recherche, filtre par matière, résumé, QCM (avec bonnes réponses), texte du cours, scores obtenus ; relancer le quiz, cartes de révision, exporter, renommer, supprimer |
| Mode quiz | questions une par une, correction en couleur, score, chronomètre, record par cours |

Plus : cartes de révision (flashcards), série de jours, thème clair / sombre, base SQLite migrée automatiquement.

## Connexion à Ollama (IA locale)

Ollama fait tourner un modèle d'IA sur ton ordinateur : gratuit, sans clé API et sans internet.

1. Installe Ollama depuis https://ollama.com puis télécharge un modèle : `ollama pull llama3.2`
2. Dans l'application : **Assistant IA > Connexion à Ollama**, coche l'activation, choisis le modèle dans la liste,
   clique sur **Tester la connexion** puis **Enregistrer**.
3. L'assistant génère alors le résumé et le QCM avec Ollama. Si le serveur est injoignable, l'application bascule sur le mode hors-ligne.

Les réglages sont enregistrés dans `~/.studyboard/settings.properties`. À défaut d'adresse enregistrée, la variable d'environnement
`OLLAMA_HOST` est utilisée (sinon `http://localhost:11434`). Le premier appel peut durer une dizaine de secondes (chargement du modèle).

## Structure

| Package | Role |
|---|---|
| `model` | StudyTask (Properties JavaFX), Course, ScoreRecord, QuizQuestion |
| `dao` | Interfaces DAO + implementations SQLite/JDBC (`studyboard.db` : tables tasks, scores, courses) |
| `service` | `AiService` (Strategy) : `OllamaAiService` (HTTP local), `OfflineAiService`, `Settings` (adresse et modèle Ollama) |
| `controller` | Controleurs FXML (dont `HistoryController`, `FlashcardsDialog`, `SettingsDialog`) |
| `export` | Export PDF / Word du resume et du QCM |
| `resources/fxml`, `css` | Vues (Scene Builder) et themes clair/sombre |

Schémas : `docs/architecture.png` (architecture) et `docs/flux_ia.png` (flux du cours au score).

## Repartition suggeree (5 personnes)

1. Layouts, TableView, formulaires (tasks.fxml)
2. Events et binding
3. Charts + CSS (dashboard, themes)
4. FXML / Scene Builder / navigation + MVC
5. SQLite (DAO) + service IA (Ollama) + historique
