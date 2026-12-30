package com.queryforge.dao;

import com.queryforge.model.ContestAttempt;

import java.sql.SQLException;
import java.util.Map;
import java.util.Set;

/**
 * Interface defining persistence operations for user progress, theory reading state,
 * contest attempts, and study timetable settings.
 *
 * Using an interface decouples business services from raw JDBC details.
 */
public interface ProgressRepository {
    Set<String> getReadSectionIds() throws SQLException;

    void setSectionRead(String sectionId, String chapterId, boolean read) throws SQLException;

    Set<String> getSolvedProblemIds() throws SQLException;

    Map<String, String> getSavedSqlMap() throws SQLException;

    /**
     * Records a problem attempt and marks it solved if accepted is true.
     * Returns true if this submission transitioned the problem from unsolved -> solved.
     */
    boolean recordProblemAttempt(String problemId, String chapterId, String submittedSql, boolean accepted)
            throws SQLException;

    String getSetting(String key, String defaultValue) throws SQLException;

    void saveSetting(String key, String value) throws SQLException;

    Map<String, ContestAttempt> getAllContestAttempts() throws SQLException;

    ContestAttempt startOrResumeContest(String contestId, int durationMinutes, int totalProblems) throws SQLException;

    ContestAttempt finishContest(String contestId, int solvedCount, int totalProblems) throws SQLException;

    void updateContestSolvedCount(String contestId, int solvedCount) throws SQLException;
}
