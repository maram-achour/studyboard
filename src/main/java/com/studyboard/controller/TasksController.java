package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.model.StudyTask;
import com.studyboard.model.TaskType;
import javafx.beans.binding.Bindings;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.function.Predicate;

public class TasksController {
    @FXML private TableView<StudyTask> table;
    @FXML private TableColumn<StudyTask, Boolean> doneCol;
    @FXML private TableColumn<StudyTask, String> titleCol;
    @FXML private TableColumn<StudyTask, String> subjectCol;
    @FXML private TableColumn<StudyTask, TaskType> typeCol;
    @FXML private TextField titleField;
    @FXML private TextField subjectField;
    @FXML private ComboBox<TaskType> typeBox;
    @FXML private Button addButton;
    @FXML private Button deleteButton;
    @FXML private Label counter;
    @FXML private ProgressBar progressBar;
    @FXML private ToggleButton filterAll;
    @FXML private ToggleButton filterTodo;
    @FXML private ToggleButton filterDone;

    private final AppState state = AppState.get();
    private final FilteredList<StudyTask> filtered = new FilteredList<>(state.getTasks(), t -> true);

    @FXML
    private void initialize() {
        setupTable();

        typeBox.getItems().setAll(TaskType.values());
        typeBox.setValue(TaskType.DEVOIR);

        // Bindings : boutons actifs seulement si le formulaire est valide / une ligne est selectionnee.
        addButton.disableProperty().bind(titleField.textProperty().isEmpty());
        deleteButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        titleField.setOnAction(e -> {
            if (!titleField.getText().isBlank()) {
                onAdd();
            }
        });

        // Filtres : Toutes / A faire / Terminees (comme des onglets)
        ToggleGroup group = new ToggleGroup();
        for (ToggleButton b : new ToggleButton[]{filterAll, filterTodo, filterDone}) {
            b.setToggleGroup(group);
        }
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            }
            applyFilter();
        });

        // Compteurs mis a jour automatiquement a chaque changement de la liste ou d'un "done".
        filterAll.textProperty().bind(Bindings.createStringBinding(
                () -> "Toutes (" + state.getTasks().size() + ")", state.getTasks()));
        filterTodo.textProperty().bind(Bindings.createStringBinding(
                () -> "À faire (" + count(false) + ")", state.getTasks()));
        filterDone.textProperty().bind(Bindings.createStringBinding(
                () -> "Terminées (" + count(true) + ")", state.getTasks()));
        counter.textProperty().bind(Bindings.createStringBinding(
                () -> count(true) + " / " + state.getTasks().size() + " terminées", state.getTasks()));
        progressBar.progressProperty().bind(Bindings.createDoubleBinding(
                () -> state.getTasks().isEmpty() ? 0 : (double) count(true) / state.getTasks().size(), state.getTasks()));
        state.getTasks().addListener((javafx.beans.InvalidationListener) o -> table.refresh());
    }

    private long count(boolean done) {
        return state.getTasks().stream().filter(t -> t.isDone() == done).count();
    }

    private void applyFilter() {
        Predicate<StudyTask> p = filterTodo.isSelected() ? t -> !t.isDone()
                : filterDone.isSelected() ? StudyTask::isDone
                : t -> true;
        filtered.setPredicate(p);
    }

    private void setupTable() {
        table.setItems(filtered);
        table.setEditable(true);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Aucune tâche ici. Ajoute-en une avec le formulaire ci-dessus."));

        doneCol.setCellValueFactory(c -> c.getValue().doneProperty());
        doneCol.setCellFactory(CheckBoxTableCell.forTableColumn(doneCol));
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        subjectCol.setCellValueFactory(new PropertyValueFactory<>("subject"));
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));

        // La matiere et le type sont affiches comme des pastilles colorees.
        subjectCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null || item.isBlank()) {
                    setGraphic(null);
                } else {
                    Label chip = new Label(item);
                    chip.getStyleClass().addAll("chip", "chip-" + Math.floorMod(item.hashCode(), 6));
                    setGraphic(chip);
                }
            }
        });
        typeCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(TaskType item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label chip = new Label(item.toString());
                    chip.getStyleClass().addAll("chip", "chip-" + (item == TaskType.DEVOIR ? 0 : item == TaskType.REVISION ? 1 : 2));
                    setGraphic(chip);
                }
            }
        });

        // Une tache terminee est barree et grisee.
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(StudyTask item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("done");
                if (!empty && item != null && item.isDone()) {
                    getStyleClass().add("done");
                }
            }
        });
    }

    @FXML
    private void onAdd() {
        state.addTask(new StudyTask(titleField.getText().trim(), subjectField.getText().trim(),
                typeBox.getValue(), null, false));
        titleField.clear();
        subjectField.clear();
        titleField.requestFocus();
    }

    @FXML
    private void onDelete() {
        StudyTask selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            state.deleteTask(selected);
        }
    }
}
