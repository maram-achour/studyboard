package com.studyboard.dao;

import com.studyboard.model.Course;

import java.util.List;

/** DAO des cours (historique). Les questions du QCM sont stockees en JSON dans la meme ligne. */
public interface CourseDao {
    List<Course> findAll();

    /** Enregistre le cours et renvoie la meme fiche avec son identifiant. */
    Course insert(Course course);

    void rename(int id, String title);

    void delete(int id);
}
