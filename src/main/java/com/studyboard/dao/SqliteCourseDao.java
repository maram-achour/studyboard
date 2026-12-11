package com.studyboard.dao;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.studyboard.model.Course;
import com.studyboard.model.QuizQuestion;

import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteCourseDao implements CourseDao {
    private static final Gson GSON = new Gson();
    private static final Type QUESTIONS_TYPE = new TypeToken<List<QuizQuestion>>() { }.getType();

    @Override
    public List<Course> findAll() {
        String sql = "SELECT id, title, subject, content, summary, questions, source, created_at "
                + "FROM courses ORDER BY created_at DESC";
        List<Course> result = new ArrayList<>();
        try (Connection c = Database.connect(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                List<QuizQuestion> questions = GSON.fromJson(rs.getString("questions"), QUESTIONS_TYPE);
                result.add(new Course(rs.getInt("id"), rs.getString("title"), rs.getString("subject"),
                        rs.getString("content"), rs.getString("summary"),
                        questions == null ? List.of() : questions,
                        rs.getString("source"), LocalDateTime.parse(rs.getString("created_at"))));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lecture de l'historique impossible", e);
        }
        return result;
    }

    @Override
    public Course insert(Course course) {
        String sql = "INSERT INTO courses(title, subject, content, summary, questions, source, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, course.title());
            ps.setString(2, course.subject());
            ps.setString(3, course.content());
            ps.setString(4, course.summary());
            ps.setString(5, GSON.toJson(course.questions(), QUESTIONS_TYPE));
            ps.setString(6, course.source());
            ps.setString(7, course.createdAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                int id = keys.next() ? keys.getInt(1) : 0;
                return new Course(id, course.title(), course.subject(), course.content(), course.summary(),
                        course.questions(), course.source(), course.createdAt());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Enregistrement du cours impossible", e);
        }
    }

    @Override
    public void rename(int id, String title) {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("UPDATE courses SET title = ? WHERE id = ?")) {
            ps.setString(1, title);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Renommage du cours impossible", e);
        }
    }

    @Override
    public void delete(int id) {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM courses WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Suppression du cours impossible", e);
        }
    }
}
