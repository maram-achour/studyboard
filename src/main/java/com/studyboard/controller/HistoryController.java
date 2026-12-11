package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.SceneNavigator;
import com.studyboard.model.Course;
import com.studyboard.model.ScoreRecord;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Historique : tous les cours enregistres avec leur resume, leur QCM et les scores obtenus. */
public class HistoryController {
    private static final String ALL = "Toutes les matieres";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yy");
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private TextField searchField;
    @FXML private ComboBox<String> subjectFilter;
    @FXML private TableView<Course> table;
    @FXML private TableColumn<Course, String> dateCol;
    @FXML private TableColumn<Course, String> titleCol;
    @FXML private TableColumn<Course, String> subjectCol;
    @FXML private TableColumn<Course, Number> questionsCol;
    @FXML private TableColumn<Course, String> bestCol;
    @FXML private Label countLabel;

    @FXML private VBox detailBox;
    @FXML private VBox emptyBox;
    @FXML private Label detailTitle;
    @FXML private FlowPane metaBox;
    @FXML private VBox summaryBox;
    @FXML private VBox qcmBox;
    @FXML private TextArea contentArea;
    @FXML private ListView<String> scoresList;
    @FXML private Button quizButton;
    @FXML private Button cardsButton;
    @FXML private Button pdfButton;
    @FXML private Button wordButton;
    @FXML private Button renameButton;
    @FXML private Button deleteButton;

    private final AppState state = AppState.get();
    private final FilteredList<Course> filtered = new FilteredList<>(state.getCourses(), c -> true);

    @FXML
    private void initialize() {
        setupTable();

        // Recherche + filtre par matiere
        searchField.textProperty().addListener((obs, old, text) -> applyFilter());
        subjectFilter.valueProperty().addListener((obs, old, value) -> applyFilter());
        state.getCourses().addListener((javafx.beans.InvalidationListener) o -> refreshSubjects());
        refreshSubjects();

        // Les scores peuvent changer pendant la session : la colonne "meilleur" et la liste des essais se mettent a jour
        state.getScores().addListener((javafx.beans.InvalidationListener) o -> {
            table.refresh();
            showDetail(table.getSelectionModel().getSelectedItem());
        });

        // Boutons actifs seulement si un cours est selectionne
        for (Button b : new Button[]{quizButton, pdfButton, wordButton, renameButton, deleteButton}) {
            b.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        }
        cardsButton.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            Course c = table.getSelectionModel().getSelectedItem();
            return c == null || c.questions().isEmpty();
        }, table.getSelectionModel().selectedItemProperty()));

        countLabel.textProperty().bind(Bindings.size(filtered).asString("%d cours"));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, now) -> showDetail(now));
        if (!filtered.isEmpty()) {
            table.getSelectionModel().selectFirst();
        } else {
            showDetail(null);
        }
    }

    private void setupTable() {
        table.setItems(filtered);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().createdAt().format(DAY)));
        titleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().title()));
        subjectCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().subject()));
        questionsCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().questions().size()));
        bestCol.setCellValueFactory(c -> new SimpleStringProperty(bestText(c.getValue())));

        // La matiere est affichee comme une pastille coloree
        subjectCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setGraphic(chip(item));
                    setText(null);
                }
            }
        });
        table.setPlaceholder(new Label("Aucun cours enregistre pour le moment."));
    }

    private static Label chip(String subject) {
        Label chip = new Label(subject);
        chip.getStyleClass().addAll("chip", "chip-" + Math.floorMod(subject.hashCode(), 6));
        return chip;
    }

    private String bestText(Course c) {
        double best = state.bestPercent(c.id());
        return best < 0 ? "-" : Math.round(best) + " %";
    }

    private void applyFilter() {
        String q = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();
        String subject = subjectFilter.getValue();
        filtered.setPredicate(c ->
                (subject == null || subject.equals(ALL) || subject.equals(c.subject()))
                        && (q.isEmpty() || c.title().toLowerCase().contains(q)
                        || c.subject().toLowerCase().contains(q) || c.content().toLowerCase().contains(q)));
    }

    private void refreshSubjects() {
        String selected = subjectFilter.getValue();
        List<String> subjects = new ArrayList<>();
        subjects.add(ALL);
        state.getCourses().stream().map(Course::subject).distinct().sorted().forEach(subjects::add);
        subjectFilter.setItems(FXCollections.observableArrayList(subjects));
        subjectFilter.setValue(selected != null && subjects.contains(selected) ? selected : ALL);
    }

    private void showDetail(Course c) {
        boolean has = c != null;
        detailBox.setVisible(has);
        detailBox.setManaged(has);
        emptyBox.setVisible(!has);
        emptyBox.setManaged(!has);
        if (!has) {
            return;
        }
        detailTitle.setText(c.title());
        Label date = new Label("Enregistre le " + c.createdAt().format(DAY_TIME));
        date.getStyleClass().add("muted");
        Label source = new Label(c.source().startsWith("Ollama") ? "Généré avec Ollama" : "Mode hors-ligne");
        source.getStyleClass().add("muted");
        metaBox.getChildren().setAll(chip(c.subject()), date, source);

        ViewBuilders.fillSummary(summaryBox, c.summary());
        ViewBuilders.fillQcm(qcmBox, c.questions(), true);
        contentArea.setText(c.content());

        List<String> attempts = new ArrayList<>();
        for (ScoreRecord s : state.getScores()) {
            if (s.courseId() == c.id()) {
                attempts.add(s.date().format(DAY_TIME) + "   -   " + s.score() + " / " + s.total()
                        + "  (" + Math.round(s.percent()) + " %)   -   " + String.format("%02d:%02d", s.seconds() / 60, s.seconds() % 60));
            }
        }
        java.util.Collections.reverse(attempts);
        scoresList.setItems(FXCollections.observableArrayList(attempts));
        scoresList.setPlaceholder(new Label("Quiz pas encore joue pour ce cours."));
    }

    private Course selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    @FXML
    private void onQuiz() {
        Course c = selected();
        if (c != null && !c.questions().isEmpty()) {
            state.setCurrentQuiz(c.questions(), c.title(), c.id());
            SceneNavigator.showView("quiz");
        }
    }

    @FXML
    private void onCards() {
        Course c = selected();
        if (c != null) {
            FlashcardsDialog.show(table.getScene().getWindow(), c);
        }
    }

    @FXML
    private void onExportPdf() {
        export(true);
    }

    @FXML
    private void onExportWord() {
        export(false);
    }

    private void export(boolean pdf) {
        Course c = selected();
        if (c != null) {
            ExportActions.export(table.getScene().getWindow(), pdf, c.title(), c.subject(), c.summary(), c.questions());
        }
    }

    @FXML
    private void onRename() {
        Course c = selected();
        if (c == null) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog(c.title());
        dialog.setTitle("Renommer le cours");
        dialog.setHeaderText(null);
        dialog.setContentText("Nouveau titre :");
        Optional<String> answer = dialog.showAndWait();
        answer.map(String::trim).filter(t -> !t.isEmpty()).ifPresent(t -> {
            state.renameCourse(c, t);
            state.getCourses().stream().filter(x -> x.id() == c.id()).findFirst()
                    .ifPresent(table.getSelectionModel()::select);
        });
    }

    @FXML
    private void onDelete() {
        Course c = selected();
        if (c == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Supprimer \"" + c.title() + "\" de l'historique ?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        Optional<ButtonType> answer = confirm.showAndWait();
        if (answer.isPresent() && answer.get() == ButtonType.YES) {
            state.deleteCourse(c);
        }
    }
}
