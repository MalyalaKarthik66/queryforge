package com.queryforge.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single test case for an executable SQL problem.
 * Each test case seeds its own input rows inside an isolated PostgreSQL schema
 * and validates the query result against expected columns and rows.
 */
public class TestCase {
    private int index;
    private String name;
    private boolean hidden;
    private String seedSql;
    // Optional post-DML verification SELECT (used for INSERT/UPDATE/DELETE exercises
    // when the user's statement modifies table state without a RETURNING clause)
    private String verifySql;
    private List<String> expectedColumns = new ArrayList<>();
    private List<List<String>> expectedRows = new ArrayList<>();
    private boolean orderSensitive = false;

    public TestCase() {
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

    public String getSeedSql() {
        return seedSql;
    }

    public void setSeedSql(String seedSql) {
        this.seedSql = seedSql;
    }

    public String getVerifySql() {
        return verifySql;
    }

    public void setVerifySql(String verifySql) {
        this.verifySql = verifySql;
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

    public boolean isOrderSensitive() {
        return orderSensitive;
    }

    public void setOrderSensitive(boolean orderSensitive) {
        this.orderSensitive = orderSensitive;
    }
}
