package com.studyboard.model;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/** Un devoir, une revision ou une echeance. Les attributs sont des Properties JavaFX (binding). */
public class StudyTask {
    private int id;
    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty subject = new SimpleStringProperty();
    private final ObjectProperty<TaskType> type = new SimpleObjectProperty<>(TaskType.DEVOIR);
    private final ObjectProperty<LocalDate> dueDate = new SimpleObjectProperty<>();
    private final BooleanProperty done = new SimpleBooleanProperty(false);

    public StudyTask(String title, String subject, TaskType type, LocalDate dueDate, boolean done) {
        this.title.set(title);
        this.subject.set(subject);
        this.type.set(type);
        this.dueDate.set(dueDate);
        this.done.set(done);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public StringProperty titleProperty() { return title; }
    public String getTitle() { return title.get(); }

    public StringProperty subjectProperty() { return subject; }
    public String getSubject() { return subject.get(); }

    public ObjectProperty<TaskType> typeProperty() { return type; }
    public TaskType getType() { return type.get(); }

    public ObjectProperty<LocalDate> dueDateProperty() { return dueDate; }
    public LocalDate getDueDate() { return dueDate.get(); }

    public BooleanProperty doneProperty() { return done; }
    public boolean isDone() { return done.get(); }
}
