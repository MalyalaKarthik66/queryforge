package com.queryforge.config;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

/**
 * Initializes QueryForge's persistent application tables in PostgreSQL.
 *
 * Notice all tables live in the dedicated 'qf_app' schema so that user SQL
 * sandbox executions (which run in isolated temporary schemas) can never
 * accidentally see or modify QueryForge's progress tables.
 */
public class SchemaInitializer {
    private final DatabaseConnectionManager connectionManager;

    public SchemaInitializer(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public void initializeSchema() throws SQLException {
        try (Connection conn = connectionManager.getConnection();
             Statement stmt = conn.createStatement()) {

            // Dedicated schema for application metadata & user progress
            stmt.execute("CREATE SCHEMA IF NOT EXISTS qf_app");

            // 1. User preferences & timetable start date
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS qf_app.user_settings (
                    setting_key   VARCHAR(100) PRIMARY KEY,
                    setting_value TEXT NOT NULL,
                    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
                )
            """);

            // 2. Theory sections marked as read
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS qf_app.section_progress (
                    section_id    VARCHAR(100) PRIMARY KEY,
                    chapter_id    VARCHAR(100) NOT NULL,
                    is_read       BOOLEAN NOT NULL DEFAULT TRUE,
                    read_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
                )
            """);

            // 3. Solved SQL problems (only marked solved when ALL test cases PASS on Submit)
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS qf_app.problem_progress (
                    problem_id    VARCHAR(100) PRIMARY KEY,
                    chapter_id    VARCHAR(100) NOT NULL,
                    is_solved     BOOLEAN NOT NULL DEFAULT FALSE,
                    best_sql      TEXT,
                    solved_at     TIMESTAMPTZ,
                    attempts      INT NOT NULL DEFAULT 0,
                    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
                )
            """);

            // 4. Full submission history (both Chapter & Contest submissions)
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS qf_app.submissions (
                    submission_id    BIGSERIAL PRIMARY KEY,
                    problem_id       VARCHAR(100) NOT NULL,
                    problem_title    VARCHAR(255) NOT NULL,
                    chapter_id       VARCHAR(100) NOT NULL,
                    contest_id       VARCHAR(100),
                    submitted_sql    TEXT NOT NULL,
                    verdict          VARCHAR(40) NOT NULL,
                    passed_tests     INT NOT NULL DEFAULT 0,
                    total_tests      INT NOT NULL DEFAULT 0,
                    execution_ms     BIGINT NOT NULL DEFAULT 0,
                    error_message    TEXT,
                    submitted_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
                )
            """);

            // 5. Contest sessions (tracks start time, end time, status, and score)
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS qf_app.contest_attempts (
                    contest_id       VARCHAR(100) PRIMARY KEY,
                    status           VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
                    started_at       TIMESTAMPTZ,
                    finished_at      TIMESTAMPTZ,
                    duration_minutes INT NOT NULL,
                    solved_count     INT NOT NULL DEFAULT 0,
                    total_problems   INT NOT NULL DEFAULT 0
                )
            """);

            // Initialize default timetable start date if not yet set
            ensureSetting(conn, "timetable_start_date", LocalDate.now().toString());
            ensureSetting(conn, "theme", "dark");

            System.out.println("[DB] QueryForge PostgreSQL schema (qf_app) verified.");
        }
    }

    private void ensureSetting(Connection conn, String key, String defaultValue) throws SQLException {
        String checkSql = "SELECT 1 FROM qf_app.user_settings WHERE setting_key = ?";
        try (PreparedStatement check = conn.prepareStatement(checkSql)) {
            check.setString(1, key);
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        String insertSql = "INSERT INTO qf_app.user_settings (setting_key, setting_value) VALUES (?, ?)";
        try (PreparedStatement insert = conn.prepareStatement(insertSql)) {
            insert.setString(1, key);
            insert.setString(2, defaultValue);
            insert.executeUpdate();
        }
    }
}
