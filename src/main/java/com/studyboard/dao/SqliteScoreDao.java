package com.studyboard.dao;

import com.studyboard.model.ScoreRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteScoreDao implements ScoreDao {

    @Override
    public List<ScoreRecord> findAll() {
        List<ScoreRecord> result = new ArrayList<>();
        try (Connection c = Database.connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, played_at, subject, score, total, seconds, course_id FROM scores ORDER BY played_at")) {
            while (rs.next()) {
                result.add(new ScoreRecord(
                        rs.getInt("id"),
                        LocalDateTime.parse(rs.getString("played_at")),
                        rs.getString("subject"),
                        rs.getInt("score"),
                        rs.getInt("total"),
                        rs.getInt("seconds"),
                        rs.getInt("course_id")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture des scores impossible", e);
        }
        return result;
    }

    @Override
    public void insert(ScoreRecord r) {
        String sql = "INSERT INTO scores(played_at, subject, score, total, seconds, course_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, r.date().toString());
            ps.setString(2, r.subject());
            ps.setInt(3, r.score());
            ps.setInt(4, r.total());
            ps.setInt(5, r.seconds());
            ps.setInt(6, r.courseId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Enregistrement du score impossible", e);
        }
    }
}
