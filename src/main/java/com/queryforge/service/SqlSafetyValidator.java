package com.queryforge.service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validates user-submitted SQL before execution in the PostgreSQL sandbox.
 *
 * Defense-in-depth approach (great talking point in interviews):
 * 1. Application-level safety check blocks admin/system keywords, schema escapes,
 *    multi-statement injection, and DoS functions (like pg_sleep).
 * 2. Database-level isolation runs every query inside a unique temporary schema,
 *    with SET LOCAL search_path, a strict 3-second statement_timeout, and guaranteed rollback.
 */
public class SqlSafetyValidator {

    private static final List<Pattern> FORBIDDEN_PATTERNS = List.of(
            Pattern.compile("\\bqf_app\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bpg_sleep\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bpg_read_file\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bpg_read_binary_file\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bpg_ls_dir\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bpg_terminate_backend\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bpg_cancel_backend\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdblink\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\blo_import\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\blo_export\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bsearch_path\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\balter\\s+system\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\s+role\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\balter\\s+role\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdrop\\s+role\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\s+user\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdrop\\s+database\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdrop\\s+schema\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\s+database\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\s+schema\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bgrant\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\brevoke\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcopy\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bvacuum\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bset\\s+role\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\breset\\s+role\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdo\\s+\\$", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\s+function\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\s+procedure\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\s+extension\\b", Pattern.CASE_INSENSITIVE)
    );

    private static final List<Pattern> READ_ONLY_FORBIDDEN = List.of(
            Pattern.compile("\\binsert\\b", Pattern.CASE_INSENSITIVE),
            // Allow "FOR UPDATE" in SELECT row-locking queries, while blocking standalone UPDATE DML
            Pattern.compile("(?<!for\\s)\\bupdate\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdelete\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdrop\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\balter\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\btruncate\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bcreate\\b", Pattern.CASE_INSENSITIVE)
    );

    /**
     * Validates a user SQL query. Returns null if safe, or a descriptive error message if blocked.
     */
    public String validate(String rawSql, boolean allowDml) {
        if (rawSql == null || rawSql.isBlank()) {
            return "SQL query cannot be empty.";
        }

        if (rawSql.length() > 15_000) {
            return "SQL query exceeds maximum allowed length (15,000 characters).";
        }

        String sanitized = stripCommentsAndStringLiterals(rawSql).trim();
        if (sanitized.isEmpty()) {
            return "SQL query contains only comments. Please write a valid SQL query.";
        }

        // Strip a single optional trailing semicolon
        if (sanitized.endsWith(";")) {
            sanitized = sanitized.substring(0, sanitized.length() - 1).trim();
        }

        // Prevent multi-statement chaining (e.g., "SELECT 1; DROP TABLE users;")
        if (sanitized.contains(";")) {
            return "Only a single SQL statement is allowed per execution. Remove extra semicolons.";
        }

        // Check globally forbidden patterns
        for (Pattern pattern : FORBIDDEN_PATTERNS) {
            if (pattern.matcher(sanitized).find()) {
                return "Blocked by SQL Sandbox: statement references a restricted command or system function.";
            }
        }

        // Strip leading parentheses for parenthesized set-operations like (SELECT ... EXCEPT ...) UNION (...)
        String leadingStripped = sanitized.replaceFirst("^\\(\\s*", "");
        String upper = leadingStripped.toUpperCase(Locale.ROOT);
        if (!allowDml) {
            // Read-only query problems must start with SELECT, WITH, or VALUES
            if (!upper.startsWith("SELECT") && !upper.startsWith("WITH") && !upper.startsWith("VALUES")) {
                return "Only SELECT / WITH (CTE) queries are allowed for this problem.";
            }
            // Collapse extra whitespace so "FOR   UPDATE" matches negative lookbehind reliably
            String normalizedSpaces = sanitized.replaceAll("\\s+", " ");
            for (Pattern pattern : READ_ONLY_FORBIDDEN) {
                if (pattern.matcher(normalizedSpaces).find()) {
                    return "Modifying statements (INSERT/UPDATE/DELETE/DDL) are not allowed for this problem.";
                }
            }
        } else {
            // DML problems allow SELECT, WITH, INSERT, UPDATE, DELETE (still no DDL/DROP/TRUNCATE)
            if (!upper.startsWith("SELECT") && !upper.startsWith("WITH")
                    && !upper.startsWith("INSERT") && !upper.startsWith("UPDATE")
                    && !upper.startsWith("DELETE")) {
                return "Only SELECT, WITH, INSERT, UPDATE, or DELETE statements are allowed for this problem.";
            }
            if (Pattern.compile("\\b(drop|alter|truncate|create)\\b", Pattern.CASE_INSENSITIVE)
                    .matcher(sanitized).find()) {
                return "DDL statements (CREATE/ALTER/DROP/TRUNCATE) are restricted in the sandbox.";
            }
        }

        return null; // Safe to execute
    }

    /**
     * Validates a multi-statement SQL script for the interactive SQL Compiler / Playground.
     * Allows CREATE TABLE, INSERT, UPDATE, DELETE, SELECT, WITH, EXPLAIN, etc. inside the
     * isolated temporary schema, while still blocking system/admin escapes and qf_app access.
     */
    public String validatePlaygroundScript(String rawSql) {
        if (rawSql == null || rawSql.isBlank()) {
            return "SQL script cannot be empty.";
        }
        if (rawSql.length() > 30_000) {
            return "SQL script exceeds maximum allowed length (30,000 characters).";
        }
        String sanitized = stripCommentsAndStringLiterals(rawSql).trim();
        if (sanitized.isEmpty()) {
            return "SQL script contains only comments.";
        }
        for (Pattern pattern : FORBIDDEN_PATTERNS) {
            if (pattern.matcher(sanitized).find()) {
                return "Blocked by SQL Sandbox: script references a restricted system command or function.";
            }
        }
        return null;
    }

    /**
     * Strips SQL comments (-- and /* *\/) and single-quoted string literals so keyword
     * detection cannot be tricked by comments and does not false-positive on text values.
     */
    String stripCommentsAndStringLiterals(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        int len = sql.length();
        int i = 0;

        while (i < len) {
            char c = sql.charAt(i);
            char next = (i + 1 < len) ? sql.charAt(i + 1) : '\0';

            // Single-line comment --
            if (c == '-' && next == '-') {
                i += 2;
                while (i < len && sql.charAt(i) != '\n') {
                    i++;
                }
                out.append(' ');
                continue;
            }

            // Block comment /* ... */
            if (c == '/' && next == '*') {
                i += 2;
                while (i + 1 < len && !(sql.charAt(i) == '*' && sql.charAt(i + 1) == '/')) {
                    i++;
                }
                i += 2;
                out.append(' ');
                continue;
            }

            // Single-quoted string literal '...' (handling escaped '')
            if (c == '\'') {
                i++;
                while (i < len) {
                    if (sql.charAt(i) == '\'') {
                        if (i + 1 < len && sql.charAt(i + 1) == '\'') {
                            i += 2; // Escaped quote inside literal
                            continue;
                        }
                        i++;
                        break;
                    }
                    i++;
                }
                out.append(" '' ");
                continue;
            }

            out.append(c);
            i++;
        }

        return out.toString();
    }
}
