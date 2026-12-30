package com.queryforge.dao;

import com.queryforge.config.DatabaseConnectionManager;
import com.queryforge.model.Submission;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * PostgreSQL JDBC implementation of SubmissionRepository.
 * Uses RETURNING submission_id (PostgreSQL DML feature) to obtain the generated ID atomically.
 */
public class JdbcSubmissionDao implements SubmissionRepository {
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm:ss").withZone(ZoneId.systemDefault());

    private final DatabaseConnectionManager connectionManager;

    public JdbcSubmissionDao(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public long saveSubmission(Submission sub) throws SQLException {
        String sql = """
            INSERT INTO qf_app.submissions
                (problem_id, problem_title, chapter_id, contest_id, submitted_sql,
                 verdict, passed_tests, total_tests, execution_ms, error_message)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING submission_id
        """;

        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sub.getProblemId());
            ps.setString(2, sub.getProblemTitle());
            ps.setString(3, sub.getChapterId());
            ps.setString(4, sub.getContestId());
            ps.setString(5, sub.getSubmittedSql());
            ps.setString(6, sub.getVerdict());
            ps.setInt(7, sub.getPassedTests());
            ps.setInt(8, sub.getTotalTests());
            ps.setLong(9, sub.getExecutionMs());
            ps.setString(10, sub.getErrorMessage());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("submission_id");
                }
            }
        }
        return -1L;
    }

    @Override
    public List<Submission> getSubmissionsByProblem(String problemId, int limit) throws SQLException {
        String sql = """
            SELECT submission_id, problem_id, problem_title, chapter_id, contest_id,
                   submitted_sql, verdict, passed_tests, total_tests, execution_ms,
                   error_message, submitted_at
            FROM qf_app.submissions
            WHERE problem_id = ?
            ORDER BY submitted_at DESC
            LIMIT ?
        """;
        List<Submission> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, problemId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<Submission> getRecentSubmissions(int limit) throws SQLException {
        String sql = """
            SELECT submission_id, problem_id, problem_title, chapter_id, contest_id,
                   submitted_sql, verdict, passed_tests, total_tests, execution_ms,
                   error_message, submitted_at
            FROM qf_app.submissions
            ORDER BY submitted_at DESC
            LIMIT ?
        """;
        List<Submission> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private Submission mapRow(ResultSet rs) throws SQLException {
        Submission s = new Submission();
        s.setSubmissionId(rs.getLong("submission_id"));
        s.setProblemId(rs.getString("problem_id"));
        s.setProblemTitle(rs.getString("problem_title"));
        s.setChapterId(rs.getString("chapter_id"));
        s.setContestId(rs.getString("contest_id"));
        s.setSubmittedSql(rs.getString("submitted_sql"));
        s.setVerdict(rs.getString("verdict"));
        s.setPassedTests(rs.getInt("passed_tests"));
        s.setTotalTests(rs.getInt("total_tests"));
        s.setExecutionMs(rs.getLong("execution_ms"));
        s.setErrorMessage(rs.getString("error_message"));
        Timestamp ts = rs.getTimestamp("submitted_at");
        if (ts != null) {
            s.setSubmittedAt(DISPLAY_FMT.format(ts.toInstant()));
        }
        return s;
    }
}
