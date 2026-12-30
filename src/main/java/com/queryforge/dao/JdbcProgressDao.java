package com.queryforge.dao;

import com.queryforge.config.DatabaseConnectionManager;
import com.queryforge.model.ContestAttempt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * PostgreSQL JDBC implementation of ProgressRepository.
 * Uses PreparedStatements everywhere to prevent SQL injection and
 * PostgreSQL's atomic ON CONFLICT DO UPDATE for idempotent upserts.
 */
public class JdbcProgressDao implements ProgressRepository {
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm:ss").withZone(ZoneId.systemDefault());

    private final DatabaseConnectionManager connectionManager;

    public JdbcProgressDao(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Set<String> getReadSectionIds() throws SQLException {
        Set<String> readIds = new HashSet<>();
        String sql = "SELECT section_id FROM qf_app.section_progress WHERE is_read = TRUE";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                readIds.add(rs.getString("section_id"));
            }
        }
        return readIds;
    }

    @Override
    public void setSectionRead(String sectionId, String chapterId, boolean read) throws SQLException {
        String sql = """
            INSERT INTO qf_app.section_progress (section_id, chapter_id, is_read, read_at)
            VALUES (?, ?, ?, NOW())
            ON CONFLICT (section_id)
            DO UPDATE SET is_read = EXCLUDED.is_read, read_at = NOW()
        """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sectionId);
            ps.setString(2, chapterId);
            ps.setBoolean(3, read);
            ps.executeUpdate();
        }
    }

    @Override
    public Set<String> getSolvedProblemIds() throws SQLException {
        Set<String> solvedIds = new HashSet<>();
        String sql = "SELECT problem_id FROM qf_app.problem_progress WHERE is_solved = TRUE";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                solvedIds.add(rs.getString("problem_id"));
            }
        }
        return solvedIds;
    }

    @Override
    public Map<String, String> getSavedSqlMap() throws SQLException {
        Map<String, String> saved = new HashMap<>();
        String sql = "SELECT problem_id, best_sql FROM qf_app.problem_progress WHERE best_sql IS NOT NULL";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                saved.put(rs.getString("problem_id"), rs.getString("best_sql"));
            }
        }
        return saved;
    }

    @Override
    public boolean recordProblemAttempt(String problemId, String chapterId, String submittedSql, boolean accepted)
            throws SQLException {
        try (Connection conn = connectionManager.getConnection()) {
            boolean wasAlreadySolved = false;
            String checkSql = "SELECT is_solved FROM qf_app.problem_progress WHERE problem_id = ?";
            try (PreparedStatement check = conn.prepareStatement(checkSql)) {
                check.setString(1, problemId);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        wasAlreadySolved = rs.getBoolean("is_solved");
                    }
                }
            }

            // Once a problem is marked solved, a later failed experiment should NOT untick it.
            String upsertSql = """
                INSERT INTO qf_app.problem_progress (problem_id, chapter_id, is_solved, best_sql, solved_at, attempts, updated_at)
                VALUES (?, ?, ?, ?, CASE WHEN ? THEN NOW() ELSE NULL END, 1, NOW())
                ON CONFLICT (problem_id)
                DO UPDATE SET
                    is_solved  = qf_app.problem_progress.is_solved OR EXCLUDED.is_solved,
                    best_sql   = CASE
                                     WHEN EXCLUDED.is_solved THEN EXCLUDED.best_sql
                                     WHEN qf_app.problem_progress.is_solved THEN qf_app.problem_progress.best_sql
                                     ELSE EXCLUDED.best_sql
                                 END,
                    solved_at  = COALESCE(qf_app.problem_progress.solved_at, EXCLUDED.solved_at),
                    attempts   = qf_app.problem_progress.attempts + 1,
                    updated_at = NOW()
            """;

            try (PreparedStatement upsert = conn.prepareStatement(upsertSql)) {
                upsert.setString(1, problemId);
                upsert.setString(2, chapterId);
                upsert.setBoolean(3, accepted);
                upsert.setString(4, submittedSql);
                upsert.setBoolean(5, accepted);
                upsert.executeUpdate();
            }

            return accepted && !wasAlreadySolved;
        }
    }

    @Override
    public String getSetting(String key, String defaultValue) throws SQLException {
        String sql = "SELECT setting_value FROM qf_app.user_settings WHERE setting_key = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("setting_value");
                }
            }
        }
        return defaultValue;
    }

    @Override
    public void saveSetting(String key, String value) throws SQLException {
        String sql = """
            INSERT INTO qf_app.user_settings (setting_key, setting_value, updated_at)
            VALUES (?, ?, NOW())
            ON CONFLICT (setting_key)
            DO UPDATE SET setting_value = EXCLUDED.setting_value, updated_at = NOW()
        """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        }
    }

    @Override
    public Map<String, ContestAttempt> getAllContestAttempts() throws SQLException {
        Map<String, ContestAttempt> map = new HashMap<>();
        String sql = """
            SELECT contest_id, status, started_at, finished_at, duration_minutes, solved_count, total_problems
            FROM qf_app.contest_attempts
        """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ContestAttempt attempt = mapAttempt(rs);
                map.put(attempt.getContestId(), attempt);
            }
        }
        return map;
    }

    @Override
    public ContestAttempt startOrResumeContest(String contestId, int durationMinutes, int totalProblems)
            throws SQLException {
        try (Connection conn = connectionManager.getConnection()) {
            ContestAttempt existing = findContestAttempt(conn, contestId);
            if (existing != null && "IN_PROGRESS".equals(existing.getStatus())) {
                return existing;
            }

            String sql = """
                INSERT INTO qf_app.contest_attempts (contest_id, status, started_at, finished_at, duration_minutes, solved_count, total_problems)
                VALUES (?, 'IN_PROGRESS', NOW(), NULL, ?, 0, ?)
                ON CONFLICT (contest_id)
                DO UPDATE SET
                    status = 'IN_PROGRESS',
                    started_at = NOW(),
                    finished_at = NULL,
                    duration_minutes = EXCLUDED.duration_minutes,
                    total_problems = EXCLUDED.total_problems
            """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, contestId);
                ps.setInt(2, durationMinutes);
                ps.setInt(3, totalProblems);
                ps.executeUpdate();
            }

            return findContestAttempt(conn, contestId);
        }
    }

    @Override
    public ContestAttempt finishContest(String contestId, int solvedCount, int totalProblems) throws SQLException {
        try (Connection conn = connectionManager.getConnection()) {
            String sql = """
                INSERT INTO qf_app.contest_attempts (contest_id, status, started_at, finished_at, duration_minutes, solved_count, total_problems)
                VALUES (?, 'COMPLETED', NOW(), NOW(), 35, ?, ?)
                ON CONFLICT (contest_id)
                DO UPDATE SET
                    status = 'COMPLETED',
                    finished_at = NOW(),
                    solved_count = EXCLUDED.solved_count,
                    total_problems = EXCLUDED.total_problems
            """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, contestId);
                ps.setInt(2, solvedCount);
                ps.setInt(3, totalProblems);
                ps.executeUpdate();
            }
            return findContestAttempt(conn, contestId);
        }
    }

    @Override
    public void updateContestSolvedCount(String contestId, int solvedCount) throws SQLException {
        String sql = "UPDATE qf_app.contest_attempts SET solved_count = ? WHERE contest_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, solvedCount);
            ps.setString(2, contestId);
            ps.executeUpdate();
        }
    }

    private ContestAttempt findContestAttempt(Connection conn, String contestId) throws SQLException {
        String sql = """
            SELECT contest_id, status, started_at, finished_at, duration_minutes, solved_count, total_problems
            FROM qf_app.contest_attempts
            WHERE contest_id = ?
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, contestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAttempt(rs);
                }
            }
        }
        return null;
    }

    private ContestAttempt mapAttempt(ResultSet rs) throws SQLException {
        ContestAttempt a = new ContestAttempt();
        a.setContestId(rs.getString("contest_id"));
        a.setStatus(rs.getString("status"));
        a.setDurationMinutes(rs.getInt("duration_minutes"));
        a.setSolvedCount(rs.getInt("solved_count"));
        a.setTotalProblems(rs.getInt("total_problems"));

        Timestamp started = rs.getTimestamp("started_at");
        Timestamp finished = rs.getTimestamp("finished_at");
        if (started != null) {
            Instant startInstant = started.toInstant();
            a.setStartedAt(DISPLAY_FMT.format(startInstant));
            if ("IN_PROGRESS".equals(a.getStatus())) {
                long elapsed = Duration.between(startInstant, Instant.now()).getSeconds();
                long total = a.getDurationMinutes() * 60L;
                a.setRemainingSeconds(Math.max(0L, total - elapsed));
            }
        }
        if (finished != null) {
            a.setFinishedAt(DISPLAY_FMT.format(finished.toInstant()));
        }
        return a;
    }
}
