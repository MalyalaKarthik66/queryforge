package com.queryforge.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of running a user's SQL query against a single test case.
 */
public class TestCaseResult {
    private int index;
    private String name;
    private boolean hidden;
    private boolean passed;
    private long executionMs;
    private String errorMessage;
    private List<String> actualColumns = new ArrayList<>();
    private List<List<String>> actualRows = new ArrayList<>();
    private List<String> expectedColumns = new ArrayList<>();
    private List<List<String>> expectedRows = new ArrayList<>();

    public TestCaseResult() {
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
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

    public List<String> getActualColumns() {
        return actualColumns;
    }

    public void setActualColumns(List<String> actualColumns) {
        this.actualColumns = actualColumns;
    }

    public List<List<String>> getActualRows() {
        return actualRows;
    }

    public void setActualRows(List<List<String>> actualRows) {
        this.actualRows = actualRows;
    }

    public List<String> getExpectedColumns() {
        return expectedColumns;
    }

    public void setExpectedColumns(List<String> expectedColumns) {
        this.expectedColumns = expectedColumns;
    }

    public List<List<String>> getExpectedRows() {
        return expectedRows;
    }

    public void setExpectedRows(List<List<String>> expectedRows) {
        this.expectedRows = expectedRows;
    }
}
