package com.queryforge.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Compares actual PostgreSQL query results against expected test case outputs.
 *
 * Handles:
 * - NULL equality
 * - Numeric normalization (e.g., "50.00" equals "50.0" or "50"; tiny floating-point tolerance 1e-4)
 * - Order-sensitive comparison (when ORDER BY is specified)
 * - Order-insensitive comparison (multiset comparison when row order does not matter)
 */
public class ResultComparator {
    private static final BigDecimal EPSILON = new BigDecimal("0.0001");

    public boolean matches(List<String> actualColumns,
                           List<List<String>> actualRows,
                           List<String> expectedColumns,
                           List<List<String>> expectedRows,
                           boolean orderSensitive) {
        if (actualRows.size() != expectedRows.size()) {
            return false;
        }

        // Check column count if expected columns are defined
        if (!expectedColumns.isEmpty() && !actualColumns.isEmpty()
                && actualColumns.size() != expectedColumns.size()) {
            return false;
        }

        if (expectedRows.isEmpty()) {
            // Both have 0 rows and matching column count
            return true;
        }

        if (orderSensitive) {
            for (int i = 0; i < expectedRows.size(); i++) {
                if (!rowsEqual(actualRows.get(i), expectedRows.get(i))) {
                    return false;
                }
            }
            return true;
        }

        // Order-insensitive comparison: normalize every row to a canonical string key and sort
        List<String> actualKeys = toCanonicalRowKeys(actualRows);
        List<String> expectedKeys = toCanonicalRowKeys(expectedRows);
        Collections.sort(actualKeys);
        Collections.sort(expectedKeys);
        return actualKeys.equals(expectedKeys);
    }

    private boolean rowsEqual(List<String> actualRow, List<String> expectedRow) {
        if (actualRow.size() != expectedRow.size()) {
            return false;
        }
        for (int i = 0; i < expectedRow.size(); i++) {
            if (!cellsEqual(actualRow.get(i), expectedRow.get(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean cellsEqual(String actual, String expected) {
        if (actual == null && expected == null) {
            return true;
        }
        if (actual == null || expected == null) {
            return false;
        }
        String a = actual.trim();
        String e = expected.trim();
        if (a.equals(e)) {
            return true;
        }
        // Normalize PostgreSQL booleans ("t"/"f" vs "true"/"false")
        if (normalizeBoolean(a).equals(normalizeBoolean(e))) {
            return true;
        }
        // Try numeric comparison using BigDecimal for exact decimal accuracy
        BigDecimal numA = tryParseNumber(a);
        BigDecimal numE = tryParseNumber(e);
        if (numA != null && numE != null) {
            return numA.subtract(numE).abs().compareTo(EPSILON) <= 0;
        }
        return false;
    }

    private List<String> toCanonicalRowKeys(List<List<String>> rows) {
        List<String> keys = new ArrayList<>(rows.size());
        for (List<String> row : rows) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) {
                    sb.append("\u001F"); // Unit separator character
                }
                sb.append(canonicalCell(row.get(i)));
            }
            keys.add(sb.toString());
        }
        return keys;
    }

    private String canonicalCell(String cell) {
        if (cell == null) {
            return "NULL";
        }
        String trimmed = cell.trim();
        if ("NULL".equals(trimmed)) {
            return "NULL";
        }
        String boolNorm = normalizeBoolean(trimmed);
        if ("true".equals(boolNorm) || "false".equals(boolNorm)) {
            return boolNorm;
        }
        BigDecimal num = tryParseNumber(trimmed);
        if (num != null) {
            // Strip trailing zeros cleanly (e.g., 10.00 -> 10, 12.50 -> 12.5)
            BigDecimal stripped = num.stripTrailingZeros();
            if (stripped.compareTo(BigDecimal.ZERO) == 0) {
                return "0";
            }
            return stripped.toPlainString();
        }
        return trimmed;
    }

    private String normalizeBoolean(String val) {
        if ("t".equalsIgnoreCase(val) || "true".equalsIgnoreCase(val)) {
            return "true";
        }
        if ("f".equalsIgnoreCase(val) || "false".equalsIgnoreCase(val)) {
            return "false";
        }
        return val;
    }

    private BigDecimal tryParseNumber(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        // Avoid parsing dates like 2024-01-01 or strings with letters
        if (value.indexOf('-') > 0 || value.indexOf(':') >= 0) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
