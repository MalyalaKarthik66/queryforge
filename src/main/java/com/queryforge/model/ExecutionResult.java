package com.queryforge.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Aggregate result returned by /run or /submit endpoints.
 */
public class ExecutionResult {
    private boolean submission;
    private long submissionId;
    private String verdict;          // ACCEPTED, WRONG_ANSWER, RUNTIME_ERROR, SAFETY_BLOCKED, TIME_LIMIT_EXCEEDED
    private int passedTests;
    private int totalTests;
    private long totalExecutionMs;
    private String errorMessage;
    private boolean newlySolved;
    private List<TestCaseResult> testResults = new ArrayList<>();

    public ExecutionResult() {
    }

    public boolean isSubmission() {
        return submission;
    }

    public void setSubmission(boolean submission) {
        this.submission = submission;
    }

    public long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(long submissionId) {
        this.submissionId = submissionId;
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

    public long getTotalExecutionMs() {
        return totalExecutionMs;
    }

    public void setTotalExecutionMs(long totalExecutionMs) {
        this.totalExecutionMs = totalExecutionMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public boolean isNewlySolved() {
        return newlySolved;
    }

    public void setNewlySolved(boolean newlySolved) {
        this.newlySolved = newlySolved;
    }

    public List<TestCaseResult> getTestResults() {
        return testResults;
    }

    public void setTestResults(List<TestCaseResult> testResults) {
        this.testResults = testResults;
    }
}
