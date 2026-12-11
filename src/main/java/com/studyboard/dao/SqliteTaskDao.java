package com.studyboard.dao;

import com.studyboard.model.StudyTask;
import com.studyboard.model.TaskType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SqliteTaskDao implements TaskDao {

    @Override
    public List<StudyTask> findAll() {
        String sql = "SELECT id, title, subject, type, due_date, done FROM tasks ORDER BY id DESC";
        List<StudyTask> result = new ArrayList<>();
        try (Connection c = Database.connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String due = rs.getString("due_date");
                StudyTask t = new StudyTask(
                        rs.getString("title"),
                        rs.getString("subject"),
                        TaskType.valueOf(rs.getString("type")),
                        due == null ? null : LocalDate.parse(due),
                        rs.getInt("done") == 1);
                t.setId(rs.getInt("id"));
                result.add(t);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture des taches impossible", e);
        }
        return result;
    }

    @Override
    public void insert(StudyTask task) {
        String sql = "INSERT INTO tasks(title, subject, type, due_date, done) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, task.getTitle());
            ps.setString(2, task.getSubject());
            ps.setString(3, task.getType().name());
            ps.setString(4, task.getDueDate() == null ? null : task.getDueDate().toString());
            ps.setInt(5, task.isDone() ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    task.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ajout de la tache impossible", e);
        }
    }

    @Override
    public void update(StudyTask task) {
        String sql = "UPDATE tasks SET title = ?, subject = ?, type = ?, due_date = ?, done = ? WHERE id = ?";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, task.getTitle());
            ps.setString(2, task.getSubject());
            ps.setString(3, task.getType().name());
            ps.setString(4, task.getDueDate() == null ? null : task.getDueDate().toString());
            ps.setInt(5, task.isDone() ? 1 : 0);
            ps.setInt(6, task.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Mise a jour de la tache impossible", e);
        }
    }

    @Override
    public void delete(int id) {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM tasks WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Suppression de la tache impossible", e);
        }
    }
}
