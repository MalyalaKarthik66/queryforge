package com.queryforge.model;

/**
 * Represents a single persisted SQL submission stored in PostgreSQL (qf_app.submissions).
 */
public class Submission {
    private long submissionId;
    private String problemId;
    private String problemTitle;
    private String chapterId;
    private String contestId;
    private String submittedSql;
    private String verdict;        // ACCEPTED, WRONG_ANSWER, RUNTIME_ERROR, SAFETY_BLOCKED, TIME_LIMIT_EXCEEDED
    private int passedTests;
    private int totalTests;
    private long executionMs;
    private String errorMessage;
    private String submittedAt;

    public Submission() {
    }

    public long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(long submissionId) {
        this.submissionId = submissionId;
    }

    public String getProblemId() {
        return problemId;
    }

    public void setProblemId(String problemId) {
        this.problemId = problemId;
    }

    public String getProblemTitle() {
        return problemTitle;
    }

    public void setProblemTitle(String problemTitle) {
        this.problemTitle = problemTitle;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public String getContestId() {
        return contestId;
    }

    public void setContestId(String contestId) {
        this.contestId = contestId;
    }

    public String getSubmittedSql() {
        return submittedSql;
    }

    public void setSubmittedSql(String submittedSql) {
        this.submittedSql = submittedSql;
    }

    public String getVerdict() {
        return verdict;
    }

    public void setVerdict(String verdict) {
        this.verdict = verdict;
    }

    public int getPassedTests() {
        return passedTests;
    }

    public void setPassedTests(int passedTests) {
        this.passedTests = passedTests;
    }

    public int getTotalTests() {
        return totalTests;
    }

    public void setTotalTests(int totalTests) {
        this.totalTests = totalTests;
    }

    public long getExecutionMs() {
        return executionMs;
    }

    public void setExecutionMs(long executionMs) {
        this.executionMs = executionMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(String submittedAt) {
        this.submittedAt = submittedAt;
    }
}
