package com.queryforge.web;

import com.google.gson.JsonObject;
import com.queryforge.service.SqlSandboxService;
import com.sun.net.httpserver.HttpExchange;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles the interactive PostgreSQL SQL Compiler / Playground endpoints:
 * - GET  /api/playground/presets  (starter schemas to experiment with)
 * - POST /api/playground/run      (executes multi-statement SQL inside an isolated rolled-back PostgreSQL schema)
 */
public class PlaygroundApiHandler extends BaseHttpHandler {
    private final SqlSandboxService sandboxService;

    public PlaygroundApiHandler(SqlSandboxService sandboxService) {
        this.sandboxService = sandboxService;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String[] parts = pathParts(exchange);

        if ("GET".equalsIgnoreCase(method) && parts.length == 3
                && "playground".equals(parts[1]) && "presets".equals(parts[2])) {
            sendJson(exchange, 200, buildPresets());
            return;
        }

        if ("POST".equalsIgnoreCase(method) && parts.length == 3
                && "playground".equals(parts[1]) && "run".equals(parts[2])) {
            JsonObject body = gson.fromJson(readRequestBody(exchange), JsonObject.class);
            String sql = (body != null && body.has("sql") && !body.get("sql").isJsonNull())
                    ? body.get("sql").getAsString() : "";
            SqlSandboxService.PlaygroundResult result = sandboxService.executePlaygroundScript(sql);
            sendJson(exchange, 200, result);
            return;
        }

        sendError(exchange, 404, "Playground API route not found");
    }

    private List<Map<String, String>> buildPresets() {
        Map<String, String> emp = new LinkedHashMap<>();
        emp.put("id", "employees");
        emp.put("name", "Employees & Window Functions");
        emp.put("sql", """
            -- Isolated PostgreSQL Playground (rolls back cleanly after every run)
            CREATE TABLE employees (
                emp_id INT PRIMARY KEY,
                full_name VARCHAR(60),
                department VARCHAR(40),
                salary NUMERIC(10,2)
            );

            INSERT INTO employees VALUES
                (1, 'Aarav Sharma', 'Engineering', 125000),
                (2, 'Diya Patel',   'Engineering', 110000),
                (3, 'Rohan Verma',  'Engineering', 125000),
                (4, 'Sneha Iyer',   'Product',     118000),
                (5, 'Kabir Rao',    'Product',      96000),
                (6, 'Meera Nair',   'Sales',        88000);

            -- Try window functions, CTEs, EXPLAIN, joins, or DML RETURNING!
            SELECT emp_id, full_name, department, salary,
                   DENSE_RANK() OVER (PARTITION BY department ORDER BY salary DESC) AS dept_rank
            FROM employees
            ORDER BY department ASC, dept_rank ASC, emp_id ASC;
            """);

        Map<String, String> shop = new LinkedHashMap<>();
        shop.put("id", "ecommerce");
        shop.put("name", "E-Commerce Orders & Joins");
        shop.put("sql", """
            CREATE TABLE customers (customer_id INT PRIMARY KEY, name VARCHAR(50), city VARCHAR(40));
            CREATE TABLE orders (order_id INT PRIMARY KEY, customer_id INT, amount NUMERIC(10,2), status VARCHAR(20));

            INSERT INTO customers VALUES (1, 'Aarav', 'Hyderabad'), (2, 'Diya', 'Bangalore'), (3, 'Rohan', 'Mumbai');
            INSERT INTO orders VALUES
                (101, 1, 1450.00, 'COMPLETED'),
                (102, 1,  650.00, 'COMPLETED'),
                (103, 2,  920.00, 'CANCELLED');

            SELECT c.name, c.city,
                   COUNT(o.order_id) AS completed_orders,
                   COALESCE(SUM(o.amount), 0) AS total_spent
            FROM customers c
            LEFT JOIN orders o ON o.customer_id = c.customer_id AND o.status = 'COMPLETED'
            GROUP BY c.customer_id, c.name, c.city
            ORDER BY total_spent DESC;
            """);

        Map<String, String> explain = new LinkedHashMap<>();
        explain.put("id", "explain");
        explain.put("name", "EXPLAIN & Index Sandbox");
        explain.put("sql", """
            CREATE TABLE txns (txn_id SERIAL PRIMARY KEY, user_id INT, amount NUMERIC(10,2), created_at DATE);
            CREATE INDEX idx_txns_user_date ON txns (user_id, created_at DESC);

            INSERT INTO txns (user_id, amount, created_at)
            SELECT (g % 50) + 1, (g * 17) % 5000, DATE '2024-01-01' + (g % 180)
            FROM generate_series(1, 500) AS g;

            EXPLAIN SELECT txn_id, amount, created_at
            FROM txns
            WHERE user_id = 7 AND created_at >= DATE '2024-04-01'
            ORDER BY created_at DESC
            LIMIT 10;
            """);

        Map<String, String> blank = new LinkedHashMap<>();
        blank.put("id", "blank");
        blank.put("name", "Blank PostgreSQL Scratchpad");
        blank.put("sql", """
            -- Write any PostgreSQL query or multi-statement script here!
            SELECT VERSION() AS postgres_version, CURRENT_DATE AS today;
            """);

        return List.of(emp, shop, explain, blank);
    }
}
