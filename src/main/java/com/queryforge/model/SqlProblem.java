package com.queryforge.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a practice or interview SQL problem with schema, sample data,
 * test cases, hints, editorial, section mapping, and optional company tags.
 */
public class SqlProblem extends CourseItem {
    private String sectionId;       // Links to a TheorySection (e.g., "ch3-s2")
    private String sectionLabel;    // Human-readable topic badge (e.g., "Section 3.2 — Ranking & Top-N")
    private String groupName;       // Sidebar group name (e.g., "Section 3.2 Problems" or "Chapter 3 Question Bank")
    private String difficulty;      // EASY, EASY_MEDIUM, MEDIUM, MEDIUM_HARD
    private String description;
    private String schemaSql;       // CREATE TABLE statements for the isolated sandbox
    private String schemaDisplay;   // Readable schema summary shown in UI
    private String starterSql;
    private String referenceSql;    // Reference solution used for editorial and automated verification
    private String editorial;
    private List<String> hints = new ArrayList<>();
    private List<String> companyTags = new ArrayList<>();
    private List<String> topicTags = new ArrayList<>();
    private boolean allowDml = false; // True only for Chapter 4/6 DML exercises (INSERT/UPDATE/DELETE)
    private List<TestCase> testCases = new ArrayList<>();

    // Populated dynamically from PostgreSQL progress table
    private boolean solved;
    private String savedSql;

    public SqlProblem() {
    }

    @Override
    public String getItemType() {
        return "PROBLEM";
    }

    public String getSectionId() {
        return sectionId;
    }

    public void setSectionId(String sectionId) {
        this.sectionId = sectionId;
    }

    public String getSectionLabel() {
        return sectionLabel;
    }

    public void setSectionLabel(String sectionLabel) {
        this.sectionLabel = sectionLabel;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSchemaSql() {
        return schemaSql;
    }

    public void setSchemaSql(String schemaSql) {
        this.schemaSql = schemaSql;
    }

    public String getSchemaDisplay() {
        return schemaDisplay;
    }

    public void setSchemaDisplay(String schemaDisplay) {
        this.schemaDisplay = schemaDisplay;
    }

    public String getStarterSql() {
        return starterSql;
    }

    public void setStarterSql(String starterSql) {
        this.starterSql = starterSql;
    }

    public String getReferenceSql() {
        return referenceSql;
    }

    public void setReferenceSql(String referenceSql) {
        this.referenceSql = referenceSql;
    }

    public String getEditorial() {
        return editorial;
    }

    public void setEditorial(String editorial) {
        this.editorial = editorial;
    }

    public List<String> getHints() {
        return hints;
    }

    public void setHints(List<String> hints) {
        this.hints = hints;
    }

    public List<String> getCompanyTags() {
        return companyTags;
    }

    public void setCompanyTags(List<String> companyTags) {
        this.companyTags = companyTags;
    }

    public List<String> getTopicTags() {
        return topicTags;
    }

    public void setTopicTags(List<String> topicTags) {
        this.topicTags = topicTags;
    }

    public boolean isAllowDml() {
        return allowDml;
    }

    public void setAllowDml(boolean allowDml) {
        this.allowDml = allowDml;
    }

    public List<TestCase> getTestCases() {
        return testCases;
    }

    public void setTestCases(List<TestCase> testCases) {
        this.testCases = testCases;
    }

    public boolean isSolved() {
        return solved;
    }

    public void setSolved(boolean solved) {
        this.solved = solved;
    }

    public String getSavedSql() {
        return savedSql;
    }

    public void setSavedSql(String savedSql) {
        this.savedSql = savedSql;
    }
}
