package com.queryforge.dao;

import com.queryforge.model.Submission;

import java.sql.SQLException;
import java.util.List;

/**
 * Interface defining persistence operations for SQL submission history.
 */
public interface SubmissionRepository {
    long saveSubmission(Submission submission) throws SQLException;

    List<Submission> getSubmissionsByProblem(String problemId, int limit) throws SQLException;

    List<Submission> getRecentSubmissions(int limit) throws SQLException;
}
