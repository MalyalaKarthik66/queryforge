package com.queryforge.service;

import com.queryforge.config.DatabaseConnectionManager;
import com.queryforge.model.ExecutionResult;
import com.queryforge.model.SqlProblem;
import com.queryforge.model.TestCase;
import com.queryforge.model.TestCaseResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Executes user SQL queries inside isolated, rolled-back PostgreSQL sandboxes
 * and validates them against problem test cases.
 *
 * Isolation lifecycle for EVERY test case:
 * 1. Open PostgreSQL connection with autoCommit = false.
 * 2. Create a unique temporary schema (qf_sb_<random>) inside the transaction.
 * 3. SET LOCAL search_path TO qf_sb_<random> (cannot see qf_app or public tables!).
 * 4. Run problem DDL (CREATE TABLE ...) and test case seed DML (INSERT INTO ...).
 * 5. SET LOCAL statement_timeout = '3000ms' so runaway/infinite queries abort safely.
 * 6. Execute the user's SQL query and capture columns + rows (capped at maxRows).
 * 7. Always rollback in finally{} — zero leftover tables, zero side effects!
 */
public class SqlSandboxService {
    private final DatabaseConnectionManager connectionManager;
    private final SqlSafetyValidator safetyValidator;
    private final ResultComparator comparator;

    public SqlSandboxService(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
        this.safetyValidator = new SqlSafetyValidator();
        this.comparator = new ResultComparator();
    }

    /**
     * Evaluates user SQL against either visible test cases (Run mode) or ALL test cases (Submit mode).
     */
    public ExecutionResult evaluate(SqlProblem problem, String userSql, boolean isSubmit) {
        ExecutionResult result = new ExecutionResult();
        result.setSubmission(isSubmit);

        // 1. Validate query safety before touching PostgreSQL
        String safetyError = safetyValidator.validate(userSql, problem.isAllowDml());
        if (safetyError != null) {
            result.setVerdict("SAFETY_BLOCKED");
            result.setErrorMessage(safetyError);
            result.setPassedTests(0);
            result.setTotalTests(countTargetTests(problem, isSubmit));
            return result;
        }

        // Trim optional trailing semicolon cleanly
        String cleanUserSql = userSql.trim();
        if (cleanUserSql.endsWith(";")) {
            cleanUserSql = cleanUserSql.substring(0, cleanUserSql.length() - 1).trim();
        }

        List<TestCase> targetCases = new ArrayList<>();
        for (TestCase tc : problem.getTestCases()) {
            if (isSubmit || !tc.isHidden()) {
                targetCases.add(tc);
            }
        }
        // Fallback: if all test cases are marked hidden in Run mode, run the first one
        if (targetCases.isEmpty() && !problem.getTestCases().isEmpty()) {
            targetCases.add(problem.getTestCases().get(0));
        }

        int passedCount = 0;
        long totalMs = 0;
        boolean hasRuntimeError = false;
        boolean hasTimeout = false;
        String firstError = null;

        for (TestCase tc : targetCases) {
            TestCaseResult tcResult = runSingleTestCase(problem, tc, cleanUserSql);
            totalMs += tcResult.getExecutionMs();

            // Mask hidden test case details if it's a hidden test case in Submit mode (still show pass/fail + error)
            if (tc.isHidden()) {
                tcResult.setHidden(true);
            }

            result.getTestResults().add(tcResult);

            if (tcResult.isPassed()) {
                passedCount++;
            } else if (tcResult.getErrorMessage() != null) {
                if (tcResult.getErrorMessage().contains("canceling statement due to statement timeout")) {
                    hasTimeout = true;
                } else {
                    hasRuntimeError = true;
                }
                if (firstError == null) {
                    firstError = tcResult.getErrorMessage();
                }
            }
        }

        result.setPassedTests(passedCount);
        result.setTotalTests(targetCases.size());
        result.setTotalExecutionMs(totalMs);
        result.setErrorMessage(firstError);

        if (passedCount == targetCases.size() && !targetCases.isEmpty()) {
            result.setVerdict("ACCEPTED");
        } else if (hasTimeout) {
            result.setVerdict("TIME_LIMIT_EXCEEDED");
        } else if (hasRuntimeError) {
            result.setVerdict("RUNTIME_ERROR");
        } else {
            result.setVerdict("WRONG_ANSWER");
        }

        return result;
    }

    /**
     * Executes a single test case inside an isolated PostgreSQL transaction and rolls back.
     */
    private TestCaseResult runSingleTestCase(SqlProblem problem, TestCase tc, String cleanUserSql) {
        TestCaseResult tcResult = new TestCaseResult();
        tcResult.setIndex(tc.getIndex());
        tcResult.setName(tc.getName());
        tcResult.setHidden(tc.isHidden());
        tcResult.setExpectedColumns(tc.getExpectedColumns());
        tcResult.setExpectedRows(tc.getExpectedRows());

        String sandboxSchema = "qf_sb_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        int timeoutSeconds = connectionManager.getConfig().getSandboxTimeoutSeconds();
        int maxRows = connectionManager.getConfig().getSandboxMaxRows();

        Connection conn = null;
        long startNanos = System.nanoTime();
        try {
            conn = connectionManager.getConnection();
            conn.setAutoCommit(false);

            try (Statement setupStmt = conn.createStatement()) {
                // Create isolated temporary schema and restrict search_path exclusively to it
                setupStmt.execute("CREATE SCHEMA " + sandboxSchema);
                setupStmt.execute("SET LOCAL search_path TO " + sandboxSchema);
                // Seed problem tables and test case data
                executeSqlBatch(setupStmt, problem.getSchemaSql());
                executeSqlBatch(setupStmt, tc.getSeedSql());
                // Enforce strict statement timeout for the user's SQL query
                setupStmt.execute("SET LOCAL statement_timeout = '" + (timeoutSeconds * 1000) + "ms'");
            }

            List<String> actualColumns = new ArrayList<>();
            List<List<String>> actualRows = new ArrayList<>();

            long queryStart = System.nanoTime();
            try (Statement userStmt = conn.createStatement()) {
                userStmt.setQueryTimeout(timeoutSeconds);
                userStmt.setMaxRows(maxRows);

                boolean hasResultSet = userStmt.execute(cleanUserSql);
                if (hasResultSet) {
                    try (ResultSet rs = userStmt.getResultSet()) {
                        extractResultSet(rs, actualColumns, actualRows, maxRows);
                    }
                } else if (problem.isAllowDml() && tc.getVerifySql() != null && !tc.getVerifySql().isBlank()) {
                    // For DML exercises where user writes INSERT/UPDATE/DELETE without RETURNING,
                    // run the problem's verification SELECT inside the same sandbox transaction
                    try (Statement verifyStmt = conn.createStatement();
                         ResultSet rs = verifyStmt.executeQuery(tc.getVerifySql())) {
                        extractResultSet(rs, actualColumns, actualRows, maxRows);
                    }
                }
            }
            long queryElapsedMs = Math.max(1L, (System.nanoTime() - queryStart) / 1_000_000L);

            tcResult.setExecutionMs(queryElapsedMs);
            tcResult.setActualColumns(actualColumns);
            tcResult.setActualRows(actualRows);

            boolean matched = comparator.matches(
                    actualColumns, actualRows,
                    tc.getExpectedColumns(), tc.getExpectedRows(),
                    tc.isOrderSensitive());
            tcResult.setPassed(matched);

        } catch (SQLException e) {
            long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
            tcResult.setExecutionMs(elapsedMs);
            tcResult.setPassed(false);
            tcResult.setErrorMessage(cleanPostgresError(e.getMessage()));
        } finally {
            if (conn != null) {
                try {
                    // Always roll back — drops temporary schema + tables automatically!
                    conn.rollback();
                } catch (SQLException ignored) {
                }
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }

        return tcResult;
    }

    /**
     * Helper method used during startup/tests to compute expected outputs from a problem's
     * reference SQL against real PostgreSQL, ensuring 100% accuracy.
     */
    public QueryTable executeRawInSandbox(String schemaSql, String seedSql, String querySql,
                                          boolean allowDml, String verifySql) throws SQLException {
        String sandboxSchema = "qf_ref_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement setupStmt = conn.createStatement()) {
                setupStmt.execute("CREATE SCHEMA " + sandboxSchema);
                setupStmt.execute("SET LOCAL search_path TO " + sandboxSchema);
                executeSqlBatch(setupStmt, schemaSql);
                executeSqlBatch(setupStmt, seedSql);
                setupStmt.execute("SET LOCAL statement_timeout = '5000ms'");

                List<String> cols = new ArrayList<>();
                List<List<String>> rows = new ArrayList<>();
                String clean = querySql.trim();
                if (clean.endsWith(";")) {
                    clean = clean.substring(0, clean.length() - 1).trim();
                }

                try (Statement stmt = conn.createStatement()) {
                    boolean hasRs = stmt.execute(clean);
                    if (hasRs) {
                        try (ResultSet rs = stmt.getResultSet()) {
                            extractResultSet(rs, cols, rows, 500);
                        }
                    } else if (allowDml && verifySql != null && !verifySql.isBlank()) {
                        try (ResultSet rs = stmt.executeQuery(verifySql)) {
                            extractResultSet(rs, cols, rows, 500);
                        }
                    }
                }
                return new QueryTable(cols, rows);
            } finally {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private void executeSqlBatch(Statement stmt, String sqlScript) throws SQLException {
        if (sqlScript == null || sqlScript.isBlank()) {
            return;
        }
        stmt.execute(sqlScript);
    }

    private void extractResultSet(ResultSet rs, List<String> columns, List<List<String>> rows, int maxRows)
            throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int colCount = meta.getColumnCount();
        for (int i = 1; i <= colCount; i++) {
            columns.add(meta.getColumnLabel(i));
        }
        int rowCount = 0;
        while (rs.next() && rowCount < maxRows) {
            List<String> row = new ArrayList<>(colCount);
            for (int i = 1; i <= colCount; i++) {
                String val = rs.getString(i);
                row.add(val == null ? "NULL" : val);
            }
            rows.add(row);
            rowCount++;
        }
    }

    private int countTargetTests(SqlProblem problem, boolean isSubmit) {
        if (isSubmit) {
            return problem.getTestCases().size();
        }
        int visible = 0;
        for (TestCase tc : problem.getTestCases()) {
            if (!tc.isHidden()) {
                visible++;
            }
        }
        return visible > 0 ? visible : Math.min(1, problem.getTestCases().size());
    }

    private String cleanPostgresError(String message) {
        if (message == null) {
            return "Unknown PostgreSQL execution error.";
        }
        // Strip internal sandbox schema prefix so error messages look clean to the learner
        return message.replaceAll("qf_sb_[a-f0-9]+\\.", "");
    }

    /**
     * Inspects all tables and sample rows seeded for a problem's visible sample test case
     * inside an isolated, rolled-back PostgreSQL schema so the frontend can display exact
     * input tables alongside the problem statement.
     */
    public List<SampleTable> inspectSampleInputTables(String schemaSql, String seedSql) {
        List<SampleTable> tables = new ArrayList<>();
        if (schemaSql == null || schemaSql.isBlank()) {
            return tables;
        }
        String sandboxSchema = "qf_inp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE SCHEMA " + sandboxSchema);
                stmt.execute("SET LOCAL search_path TO " + sandboxSchema);
                executeSqlBatch(stmt, schemaSql);
                executeSqlBatch(stmt, seedSql);

                List<String> tableNames = new ArrayList<>();
                try (ResultSet rs = stmt.executeQuery(
                        "SELECT tablename FROM pg_tables WHERE schemaname = '" + sandboxSchema + "' ORDER BY tablename")) {
                    while (rs.next()) {
                        tableNames.add(rs.getString("tablename"));
                    }
                }

                for (String tbl : tableNames) {
                    List<String> cols = new ArrayList<>();
                    List<List<String>> rows = new ArrayList<>();
                    try (ResultSet rs = stmt.executeQuery("SELECT * FROM \"" + tbl + "\" LIMIT 25")) {
                        extractResultSet(rs, cols, rows, 25);
                    }
                    tables.add(new SampleTable(tbl, cols, rows));
                }
            } finally {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException e) {
            System.err.println("Warning: Could not inspect sample input tables: " + e.getMessage());
        }
        return tables;
    }

    /**
     * Executes a free-form multi-statement PostgreSQL script in an isolated temporary schema
     * for the SQL Compiler / Playground tab. Always rolls back on completion so zero state leaks.
     */
    public PlaygroundResult executePlaygroundScript(String rawSql) {
        PlaygroundResult out = new PlaygroundResult();
        String safetyErr = safetyValidator.validatePlaygroundScript(rawSql);
        if (safetyErr != null) {
            out.setSuccess(false);
            out.setErrorMessage(safetyErr);
            return out;
        }

        List<String> statements = splitSqlStatements(rawSql);
        if (statements.isEmpty()) {
            out.setSuccess(false);
            out.setErrorMessage("No executable SQL statements found.");
            return out;
        }

        String sandboxSchema = "qf_pg_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        int timeoutSeconds = Math.max(5, connectionManager.getConfig().getSandboxTimeoutSeconds());
        int maxRows = connectionManager.getConfig().getSandboxMaxRows();

        long totalStart = System.nanoTime();
        Connection conn = null;
        try {
            conn = connectionManager.getConnection();
            conn.setAutoCommit(false);

            try (Statement setupStmt = conn.createStatement()) {
                setupStmt.execute("CREATE SCHEMA " + sandboxSchema);
                setupStmt.execute("SET LOCAL search_path TO " + sandboxSchema);
                setupStmt.execute("SET LOCAL statement_timeout = '" + (timeoutSeconds * 1000) + "ms'");
            }

            int idx = 1;
            for (String singleSql : statements) {
                long stmtStart = System.nanoTime();
                StatementOutput stmtOut = new StatementOutput();
                stmtOut.setIndex(idx++);
                stmtOut.setSqlPreview(singleSql.length() > 140 ? singleSql.substring(0, 140) + "..." : singleSql);

                try (Statement stmt = conn.createStatement()) {
                    stmt.setQueryTimeout(timeoutSeconds);
                    stmt.setMaxRows(maxRows);
                    boolean hasResultSet = stmt.execute(singleSql);
                    long ms = Math.max(1L, (System.nanoTime() - stmtStart) / 1_000_000L);
                    stmtOut.setExecutionMs(ms);

                    if (hasResultSet) {
                        List<String> cols = new ArrayList<>();
                        List<List<String>> rows = new ArrayList<>();
                        try (ResultSet rs = stmt.getResultSet()) {
                            extractResultSet(rs, cols, rows, maxRows);
                        }
                        stmtOut.setHasResultSet(true);
                        stmtOut.setColumns(cols);
                        stmtOut.setRows(rows);
                        stmtOut.setMessage(rows.size() + " row(s) returned");
                    } else {
                        int count = Math.max(0, stmt.getUpdateCount());
                        stmtOut.setHasResultSet(false);
                        stmtOut.setAffectedRows(count);
                        stmtOut.setMessage(count > 0
                                ? "Statement executed successfully (" + count + " row(s) affected)"
                                : "Statement executed successfully");
                    }
                }
                out.getStatements().add(stmtOut);
            }

            out.setSuccess(true);
            out.setTotalExecutionMs(Math.max(1L, (System.nanoTime() - totalStart) / 1_000_000L));
        } catch (SQLException e) {
            out.setSuccess(false);
            out.setTotalExecutionMs(Math.max(1L, (System.nanoTime() - totalStart) / 1_000_000L));
            out.setErrorMessage(cleanPostgresError(e.getMessage()).replaceAll("qf_pg_[a-f0-9]+\\.", ""));
        } finally {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
        return out;
    }

    /**
     * Splits a PostgreSQL script into individual statements on semicolons,
     * safely ignoring semicolons inside single quotes, double quotes, and comments.
     */
    private List<String> splitSqlStatements(String sql) {
        List<String> list = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int len = sql.length();
        boolean inSingle = false;
        boolean inDouble = false;

        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);
            char next = (i + 1 < len) ? sql.charAt(i + 1) : '\0';

            if (!inSingle && !inDouble && c == '-' && next == '-') {
                while (i < len && sql.charAt(i) != '\n') {
                    cur.append(sql.charAt(i));
                    i++;
                }
                if (i < len) cur.append('\n');
                continue;
            }
            if (!inSingle && !inDouble && c == '/' && next == '*') {
                cur.append("/*");
                i += 2;
                while (i + 1 < len && !(sql.charAt(i) == '*' && sql.charAt(i + 1) == '/')) {
                    cur.append(sql.charAt(i));
                    i++;
                }
                if (i + 1 < len) {
                    cur.append("*/");
                    i++;
                }
                continue;
            }
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                cur.append(c);
                continue;
            }
            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
                cur.append(c);
                continue;
            }
            if (c == ';' && !inSingle && !inDouble) {
                String trimmed = cur.toString().trim();
                if (!trimmed.isEmpty() && !safetyValidator.stripCommentsAndStringLiterals(trimmed).trim().isEmpty()) {
                    list.add(trimmed);
                }
                cur.setLength(0);
                continue;
            }
            cur.append(c);
        }
        String tail = cur.toString().trim();
        if (!tail.isEmpty() && !safetyValidator.stripCommentsAndStringLiterals(tail).trim().isEmpty()) {
            list.add(tail);
        }
        return list;
    }

    public static class PlaygroundResult {
        private boolean success;
        private long totalExecutionMs;
        private String errorMessage;
        private List<StatementOutput> statements = new ArrayList<>();

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public long getTotalExecutionMs() { return totalExecutionMs; }
        public void setTotalExecutionMs(long totalExecutionMs) { this.totalExecutionMs = totalExecutionMs; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public List<StatementOutput> getStatements() { return statements; }
    }

    public static class StatementOutput {
        private int index;
        private String sqlPreview;
        private boolean hasResultSet;
        private int affectedRows;
        private long executionMs;
        private String message;
        private List<String> columns = new ArrayList<>();
        private List<List<String>> rows = new ArrayList<>();

        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }
        public String getSqlPreview() { return sqlPreview; }
        public void setSqlPreview(String sqlPreview) { this.sqlPreview = sqlPreview; }
        public boolean isHasResultSet() { return hasResultSet; }
        public void setHasResultSet(boolean hasResultSet) { this.hasResultSet = hasResultSet; }
        public int getAffectedRows() { return affectedRows; }
        public void setAffectedRows(int affectedRows) { this.affectedRows = affectedRows; }
        public long getExecutionMs() { return executionMs; }
        public void setExecutionMs(long executionMs) { this.executionMs = executionMs; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public List<String> getColumns() { return columns; }
        public void setColumns(List<String> columns) { this.columns = columns; }
        public List<List<String>> getRows() { return rows; }
        public void setRows(List<List<String>> rows) { this.rows = rows; }
    }

    public static class SampleTable {
        private final String tableName;
        private final List<String> columns;
        private final List<List<String>> rows;

        public SampleTable(String tableName, List<String> columns, List<List<String>> rows) {
            this.tableName = tableName;
            this.columns = columns;
            this.rows = rows;
        }

        public String getTableName() {
            return tableName;
        }

        public List<String> getColumns() {
            return columns;
        }

        public List<List<String>> getRows() {
            return rows;
        }
    }

    public static class QueryTable {
        private final List<String> columns;
        private final List<List<String>> rows;

        public QueryTable(List<String> columns, List<List<String>> rows) {
            this.columns = columns;
            this.rows = rows;
        }

        public List<String> getColumns() {
            return columns;
        }

        public List<List<String>> getRows() {
            return rows;
        }
    }
}
