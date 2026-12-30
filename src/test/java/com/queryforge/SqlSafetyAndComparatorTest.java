package com.queryforge;

import com.queryforge.service.ResultComparator;
import com.queryforge.service.SqlSafetyValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fast unit tests verifying SQL sandbox security rules and result set comparison logic.
 */
public class SqlSafetyAndComparatorTest {
    private final SqlSafetyValidator validator = new SqlSafetyValidator();
    private final ResultComparator comparator = new ResultComparator();

    @Test
    void allowsValidSelectWithAndForUpdateQueries() {
        assertNull(validator.validate("SELECT * FROM employees WHERE salary > 50000;", false));
        assertNull(validator.validate("WITH cte AS (SELECT 1) SELECT * FROM cte", false));
        assertNull(validator.validate("(SELECT id FROM a EXCEPT SELECT id FROM b) UNION (SELECT id FROM b)", false));
        assertNull(validator.validate("SELECT wallet_id FROM wallets ORDER BY wallet_id ASC FOR UPDATE;", false));
        // String literal containing a forbidden keyword should NOT trigger false positives
        assertNull(validator.validate("SELECT 'DROP TABLE qf_app' AS msg;", false));
    }

    @Test
    void blocksDangerousSqlAndInjectionAttempts() {
        assertNotNull(validator.validate("SELECT 1; DROP TABLE employees;", false));
        assertNotNull(validator.validate("SELECT * FROM qf_app.submissions;", false));
        assertNotNull(validator.validate("SELECT pg_sleep(10);", false));
        assertNotNull(validator.validate("DELETE FROM employees;", false));
        assertNotNull(validator.validate("UPDATE employees SET salary = 0;", false));
        assertNotNull(validator.validate("DROP SCHEMA qf_app CASCADE;", true));
        assertNotNull(validator.validate("ALTER SYSTEM SET work_mem = '1GB';", true));
        assertNotNull(validator.validate("SET search_path TO qf_app;", true));
    }

    @Test
    void allowsControlledDmlWhenEnabled() {
        assertNull(validator.validate(
                "INSERT INTO inventory VALUES ('SKU-1','Laptop',5,1200) ON CONFLICT (sku) DO UPDATE SET stock = inventory.stock + EXCLUDED.stock RETURNING sku, stock;",
                true));
        assertNull(validator.validate(
                "UPDATE wallets SET balance = balance - 500, version = version + 1 WHERE wallet_id = 1 RETURNING wallet_id;",
                true));
    }

    @Test
    void comparesNumericBooleanNullAndOrderSensitivityCorrectly() {
        List<String> cols = List.of("id", "rate", "flag", "note");
        List<List<String>> expected = List.of(
                List.of("1", "50.00", "true", "NULL"),
                List.of("2", "33.33", "false", "ok")
        );
        List<List<String>> actualNormalized = List.of(
                List.of("1", "50.0", "t", "NULL"),
                List.of("2", "33.3300", "f", "ok")
        );
        List<List<String>> actualReordered = List.of(
                List.of("2", "33.33", "f", "ok"),
                List.of("1", "50", "t", "NULL")
        );

        assertTrue(comparator.matches(cols, actualNormalized, cols, expected, true));
        assertFalse(comparator.matches(cols, actualReordered, cols, expected, true));
        assertTrue(comparator.matches(cols, actualReordered, cols, expected, false));
    }
}
