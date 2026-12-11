package com.studyboard.dao;

import com.studyboard.model.ScoreRecord;

import java.util.List;

public interface ScoreDao {
    List<ScoreRecord> findAll();

    void insert(ScoreRecord record);
}
