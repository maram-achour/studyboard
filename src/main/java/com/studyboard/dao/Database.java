package com.studyboard.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Acces JDBC a la base SQLite locale (fichier studyboard.db cree au premier lancement). */
public final class Database {
    private static final String URL = "jdbc:sqlite:studyboard.db";

    private Database() {
    }

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void init() {
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        subject TEXT,
                        type TEXT NOT NULL,
                        due_date TEXT,
                        done INTEGER NOT NULL DEFAULT 0
                    )""");
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS scores (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        played_at TEXT NOT NULL,
                        subject TEXT,
                        score INTEGER NOT NULL,
                        total INTEGER NOT NULL,
                        seconds INTEGER NOT NULL,
                        course_id INTEGER NOT NULL DEFAULT 0
                    )""");
            // Historique : un cours, son resume et son QCM (questions en JSON)
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS courses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        subject TEXT,
                        content TEXT,
                        summary TEXT,
                        questions TEXT,
                        source TEXT,
                        created_at TEXT NOT NULL
                    )""");
            // Migration : les bases creees avant l'historique n'ont pas la colonne course_id
            try {
                st.executeUpdate("ALTER TABLE scores ADD COLUMN course_id INTEGER NOT NULL DEFAULT 0");
            } catch (SQLException alreadyThere) {
                // la colonne existe deja : rien a faire
            }
        } catch (SQLException e) {
            throw new DataAccessException("Initialisation de la base impossible", e);
        }
    }
}
