package com.studyboard;

import com.studyboard.dao.CourseDao;
import com.studyboard.dao.ScoreDao;
import com.studyboard.dao.SqliteCourseDao;
import com.studyboard.dao.SqliteScoreDao;
import com.studyboard.dao.SqliteTaskDao;
import com.studyboard.dao.TaskDao;
import com.studyboard.model.Course;
import com.studyboard.model.QuizQuestion;
import com.studyboard.model.SampleData;
import com.studyboard.model.ScoreRecord;
import com.studyboard.model.StudyTask;
import com.studyboard.service.AiResult;
import com.studyboard.service.AiService;
import com.studyboard.service.AiServiceFactory;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDateTime;
import java.util.List;

/** Modele partage entre tous les controleurs (singleton) : listes observables + DAO + service IA. */
public final class AppState {
    private static final AppState INSTANCE = new AppState();

    private final TaskDao taskDao = new SqliteTaskDao();
    private final ScoreDao scoreDao = new SqliteScoreDao();
    private final CourseDao courseDao = new SqliteCourseDao();
    private AiService aiService = AiServiceFactory.create();

    // L'extracteur fait que la liste notifie ses ecouteurs quand "done" change (graphiques mis a jour).
    private final ObservableList<StudyTask> tasks =
            FXCollections.observableArrayList(t -> new Observable[]{t.doneProperty()});
    private final ObservableList<ScoreRecord> scores = FXCollections.observableArrayList();
    private final ObservableList<Course> courses = FXCollections.observableArrayList();

    private final StringProperty userName = new SimpleStringProperty("Etudiant");
    private final BooleanProperty dark = new SimpleBooleanProperty(false);

    private List<QuizQuestion> currentQuiz = SampleData.demoQuiz();
    private String currentQuizSubject = "Demo JavaFX";
    private int currentCourseId = 0;

    private AppState() {
    }

    public static AppState get() {
        return INSTANCE;
    }

    public void load() {
        List<StudyTask> loaded = taskDao.findAll();
        loaded.forEach(this::track);
        tasks.setAll(loaded);
        scores.setAll(scoreDao.findAll());
        courses.setAll(courseDao.findAll());
    }

    private void track(StudyTask t) {
        t.doneProperty().addListener((obs, was, is) -> taskDao.update(t));
    }

    public void addTask(StudyTask t) {
        taskDao.insert(t);
        track(t);
        tasks.add(0, t);
    }

    public void deleteTask(StudyTask t) {
        taskDao.delete(t.getId());
        tasks.remove(t);
    }

    public void addScore(ScoreRecord r) {
        scoreDao.insert(r);
        scores.setAll(scoreDao.findAll());
    }

    // ------------------------------------------------------------------ historique des cours

    /** Enregistre un cours (texte + resume + QCM) en haut de l'historique. */
    public Course addCourse(String title, String subject, String content, AiResult result) {
        Course saved = courseDao.insert(new Course(0, title, subject, content, result.summary(),
                result.questions(), result.source(), LocalDateTime.now()));
        courses.add(0, saved);
        return saved;
    }

    public void renameCourse(Course course, String newTitle) {
        courseDao.rename(course.id(), newTitle);
        int index = courses.indexOf(course);
        if (index >= 0) {
            courses.set(index, course.withTitle(newTitle));
        }
    }

    public void deleteCourse(Course course) {
        courseDao.delete(course.id());
        courses.remove(course);
    }

    /** Meilleur score (en %) obtenu sur un cours, ou -1 si le quiz n'a jamais ete joue. */
    public double bestPercent(int courseId) {
        return scores.stream().filter(s -> s.courseId() == courseId)
                .mapToDouble(ScoreRecord::percent).max().orElse(-1);
    }

    // ------------------------------------------------------------------ quiz courant

    public void setCurrentQuiz(List<QuizQuestion> questions, String subject) {
        setCurrentQuiz(questions, subject, 0);
    }

    public void setCurrentQuiz(List<QuizQuestion> questions, String subject, int courseId) {
        this.currentQuiz = questions;
        this.currentQuizSubject = subject;
        this.currentCourseId = courseId;
    }

    public ObservableList<StudyTask> getTasks() { return tasks; }
    public ObservableList<ScoreRecord> getScores() { return scores; }
    public ObservableList<Course> getCourses() { return courses; }
    public AiService getAiService() { return aiService; }

    /** Recrée le service IA après un changement de réglages (clé API, modèle). */
    public void refreshAiService() { aiService = AiServiceFactory.create(); }
    public StringProperty userNameProperty() { return userName; }
    public BooleanProperty darkProperty() { return dark; }
    public List<QuizQuestion> getCurrentQuiz() { return currentQuiz; }
    public String getCurrentQuizSubject() { return currentQuizSubject; }
    public int getCurrentCourseId() { return currentCourseId; }
}
