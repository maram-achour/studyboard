package com.studyboard.dao;

import com.studyboard.model.StudyTask;

import java.util.List;

/** Pattern DAO : le reste de l'appli ne connait que cette interface, pas JDBC. */
public interface TaskDao {
    List<StudyTask> findAll();

    void insert(StudyTask task);

    void update(StudyTask task);

    void delete(int id);
}
