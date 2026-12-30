# **SQL Preparation — Part 2 of 6**

## **Joins, Aggregation, Set Operations, Subqueries and CTEs**



High interview importance

PostgreSQL



**Objective:** Learn how to combine multiple tables and solve business questions using SQL.

Part 1 taught you how to retrieve and filter records from one table. Part 2 takes the next step: real applications store information in multiple related tables, and you need to combine that information.

I'll explain this a little more simply than Part 1, with small tables, diagrams, examples and progressively harder queries. We'll cover all the topics in your division.

# **0. Prepare our practice database**

Imagine we're building an e-commerce application.

We have these tables:

**1. employees**

| employee_id | name    | manager_id | department_id | salary |
| ----------- | ------- | ---------- | ------------- | ------ |
| 1           | Ravi    | NULL       | 10            | 90000  |
| 2           | Priya   | 1          | 10            | 70000  |
| 3           | Karthik | 1          | 20            | 80000  |
| 4           | Ananya  | 2          | 20            | 60000  |
| 5           | Rahul   | 3          | 30            | 50000  |

**2. departments**

| department_id | department_name |
| ------------- | --------------- |
| 10            | Engineering     |
| 20            | HR              |
| 30            | Sales           |
| 40            | Finance         |

**3. customers**

| customer_id | name  |
| ----------- | ----- |
| 101         | Asha  |
| 102         | John  |
| 103         | Meera |
| 104         | David |

**4. products**

| product_id | product_name | category    |
| ---------- | ------------ | ----------- |
| 1          | Laptop       | Electronics |
| 2          | Mouse        | Electronics |
| 3          | Chair        | Furniture   |
| 4          | Table        | Furniture   |

**5. orders**

| order_id | customer_id | amount |
| -------- | ----------- | ------ |
| 501      | 101         | 50000  |
| 502      | 102         | 2000   |
| 503      | 101         | 3000   |

**6. order_items**

| order_id | product_id | quantity |
| -------- | ---------- | -------- |
| 501      | 1          | 1        |
| 501      | 2          | 2        |
| 502      | 2          | 1        |

**7. purchases**

| customer_id | product_id |
| ----------- | ---------- |
| 101         | 1          |
| 101         | 2          |
| 102         | 1          |
| 103         | 1          |
| 103         | 2          |
| 103         | 3          |

Notice:

- `employees.department_id` refers to `departments.department_id`.
- `employees.manager_id` refers to another employee's `employee_id`.
- `orders.customer_id` refers to `customers.customer_id`.
- `order_items.order_id` refers to `orders.order_id`.
- `order_items.product_id` refers to `products.product_id`.

These relationships are what make joins possible.

If you want to recreate the practice database, use this SQL:

```
CREATE TABLE departments (
    department_id INT PRIMARY KEY,
    department_name VARCHAR(50)
);

CREATE TABLE employees (
    employee_id INT PRIMARY KEY,
    name VARCHAR(50),
    manager_id INT REFERENCES employees(employee_id),
    department_id INT REFERENCES departments(department_id),
    salary NUMERIC(10, 2)
);

CREATE TABLE customers (
    customer_id INT PRIMARY KEY,
    name VARCHAR(50)
);

CREATE TABLE products (
    product_id INT PRIMARY KEY,
    product_name VARCHAR(50),
    category VARCHAR(50)
);

CREATE TABLE orders (
    order_id INT PRIMARY KEY,
    customer_id INT REFERENCES customers(customer_id),
    amount NUMERIC(10, 2)
);

CREATE TABLE order_items (
    order_id INT REFERENCES orders(order_id),
    product_id INT REFERENCES products(product_id),
    quantity INT,
    PRIMARY KEY (order_id, product_id)
);

CREATE TABLE purchases (
    customer_id INT REFERENCES customers(customer_id),
    product_id INT REFERENCES products(product_id),
    PRIMARY KEY (customer_id, product_id)
);

INSERT INTO departments VALUES
(10, 'Engineering'), (20, 'HR'),
(30, 'Sales'), (40, 'Finance');

INSERT INTO employees VALUES
(1, 'Ravi', NULL, 10, 90000),
(2, 'Priya', 1, 10, 70000),
(3, 'Karthik', 1, 20, 80000),
(4, 'Ananya', 2, 20, 60000),
(5, 'Rahul', 3, 30, 50000);

INSERT INTO customers VALUES
(101, 'Asha'), (102, 'John'),
(103, 'Meera'), (104, 'David');

INSERT INTO products VALUES
(1, 'Laptop', 'Electronics'),
(2, 'Mouse', 'Electronics'),
(3, 'Chair', 'Furniture'),
(4, 'Table', 'Furniture');

INSERT INTO orders VALUES
(501, 101, 50000),
(502, 102, 2000),
(503, 101, 3000);

INSERT INTO order_items VALUES
(501, 1, 1),
(501, 2, 2),
(502, 2, 1);

INSERT INTO purchases VALUES
(101, 1), (101, 2),
(102, 1),
(103, 1), (103, 2), (103, 3);
```

# **Topic 2.1 — Joins and anti-join patterns**

## **2.1.1 Why do we need joins?**

Suppose you want to display:

| employee_name | department_name |
| ------------- | --------------- |
| Ravi          | Engineering     |
| Priya         | Engineering     |
| Karthik       | HR              |
| Ananya        | HR              |
| Rahul         | Sales           |

But the employee table only stores `department_id`, not the department name.

The department name is stored in another table.

How do we combine them?

**Using JOIN.**

A JOIN combines rows from two or more tables based on a related column or condition.

## **A. INNER JOIN**

Returns only rows that have matching records in both tables.

Syntax:

```
SELECT columns
FROM table1
INNER JOIN table2
ON table1.common_column = table2.common_column;
```

Example:

```
SELECT
    e.name,
    d.department_name
FROM employees e
INNER JOIN departments d
ON e.department_id = d.department_id;
```

How it works:

1. Take an employee.
2. Look for a department with the same `department_id`.
3. If a match exists, combine the two records.
4. If no match exists, that employee is not returned.

**INNER JOIN — matching records only**

**Employees**

Table A

**Departments**

Table B

**Only matching department IDs**

Matched rows appear in the result

Result:

| name    | department_name |
| ------- | --------------- |
| Ravi    | Engineering     |
| Priya   | Engineering     |
| Karthik | HR              |
| Ananya  | HR              |
| Rahul   | Sales           |

Notice Finance is missing because no employee belongs to department 40.

**Remember:** `JOIN` without specifying a type means `INNER JOIN` in PostgreSQL.

## **B. LEFT JOIN**

Returns:

- Every row from the left table.
- Matching rows from the right table.
- NULL values for right-side columns when there is no match.

Example:

```
SELECT
    d.department_name,
    e.name
FROM departments d
LEFT JOIN employees e
ON d.department_id = e.department_id;
```

Result:

| department_name | name    |
| --------------- | ------- |
| Engineering     | Ravi    |
| Engineering     | Priya   |
| HR              | Karthik |
| HR              | Ananya  |
| Sales           | Rahul   |
| Finance         | NULL    |

Finance appears even though no employee belongs to it.

Why?

Because `departments` is the left table, and LEFT JOIN preserves all its rows.

**LEFT JOIN**

**Left table**

All rows preserved

**Right table**

Matches or NULL

Every left-side row remains

Typical use:

- Find every department, including empty departments.
- Find every customer, including customers without orders.
- Find every product, including products never purchased.

## **C. RIGHT JOIN**

RIGHT JOIN is the opposite of LEFT JOIN.

It preserves all rows from the right table.

```
SELECT
    e.name,
    d.department_name
FROM employees e
RIGHT JOIN departments d
ON e.department_id = d.department_id;
```

It returns every department, even if it has no employees.

In most cases, you can rewrite a RIGHT JOIN as a LEFT JOIN by swapping the table order.

For example:

```
SELECT
    e.name,
    d.department_name
FROM departments d
LEFT JOIN employees e
ON d.department_id = e.department_id;
```

Both produce the same matching relationship.

## **D. FULL OUTER JOIN**

Returns:

- All matching rows.
- Unmatched rows from the left table.
- Unmatched rows from the right table.

Example:

```
SELECT
    e.name,
    d.department_name
FROM employees e
FULL OUTER JOIN departments d
ON e.department_id = d.department_id;
```

Imagine an employee has an invalid department ID that has no matching department. FULL OUTER JOIN preserves that employee too, with NULL department information.

Our current schema uses a foreign key, so it prevents such an invalid department reference. But FULL OUTER JOIN is useful when joining external datasets that may not be perfectly aligned.

## **E. CROSS JOIN**

A CROSS JOIN produces every possible combination of rows from two tables.

Suppose:

**colors**

| color |
| ----- |
| Red   |
| Blue  |

**sizes**

| size |
| ---- |
| S    |
| M    |
| L    |

Query:

```
SELECT
    c.color,
    s.size
FROM colors c
CROSS JOIN sizes s;
```

Result:

| color | size |
| ----- | ---- |
| Red   | S    |
| Red   | M    |
| Red   | L    |
| Blue  | S    |
| Blue  | M    |
| Blue  | L    |

There are:

\\[ 2 \times 3 = 6 \\]

rows.

**Important formula:**

If table A has 5 rows and table B has 4 rows, a CROSS JOIN produces 20 rows.

This is called a Cartesian product.

Typical uses:

- Generate all product-size combinations.
- Generate all dates and store combinations.
- Build combinations for analytical calculations.

## **Join comparison**

| Join            | What it preserves          |
| --------------- | -------------------------- |
| INNER JOIN      | Matching rows only         |
| LEFT JOIN       | All left rows              |
| RIGHT JOIN      | All right rows             |
| FULL OUTER JOIN | All rows from both sides   |
| CROSS JOIN      | Every possible combination |

## **2.1.2 Joining three or more tables**

Real applications often require more than two tables.

For example, find:

- Customer name.
- Order ID.
- Product name.
- Quantity purchased.

The information is spread across four tables.

We need to connect them:

```
customers
    |
    | customer_id
    |
  orders
    |
    | order_id
    |
order_items
    |
    | product_id
    |
 products
```

SQL:

```
SELECT
    c.name AS customer_name,
    o.order_id,
    p.product_name,
    oi.quantity
FROM customers c
INNER JOIN orders o
    ON c.customer_id = o.customer_id
INNER JOIN order_items oi
    ON o.order_id = oi.order_id
INNER JOIN products p
    ON oi.product_id = p.product_id;
```

Result:

| customer_name | order_id | product_name | quantity |
| ------------- | -------- | ------------ | -------- |
| Asha          | 501      | Laptop       | 1        |
| Asha          | 501      | Mouse        | 2        |
| John          | 502      | Mouse        | 1        |

Notice Asha's order 501 has two products, so it appears in two output rows.

This is expected.

### **How to approach multi-table joins**

Don't try to write the whole query immediately.

Follow this method:

1. Identify the columns required in the final output.
2. Identify which tables contain those columns.
3. Draw the relationships between tables.
4. Start with one table.
5. Join the next table using the matching keys.
6. Continue until every required column is available.
7. Check whether joins multiply rows.

This approach is much more reliable than randomly writing JOIN statements.

## **2.1.3 Cartesian product and row-count reasoning**

This is important because joins can accidentally produce too many rows.

Suppose:

- One customer has 2 orders.
- Each order has 3 items.

After joining customers → orders → order_items, you may get 6 rows for that customer.

That is because each order contributes its item rows.

A common mistake is assuming that one customer always produces one result row.

**The number of output rows depends on how many matching records exist.**

For example:

| Customer | Orders | Items per order | Result rows |
| -------- | ------ | --------------- | ----------- |
| Asha     | 2      | 3 each          | 6           |
| John     | 1      | 2               | 2           |

This is not necessarily a bug. It depends on the required output.

But if you join two independent one-to-many relationships, row multiplication can become a serious problem.

Example:

- Customer has 2 orders.
- Customer has 3 support tickets.

Joining both directly by `customer_id` may produce:

\\[ 2 \times 3 = 6 \\]

rows for that customer.

If you then sum order amounts, you may count the same order multiple times.

A safer approach is often to aggregate each relationship separately before joining. We'll see that pattern in the problem-solving section.

## **2.1.4 Self-joins**

A self-join means joining a table with itself.

Why would we do that?

Consider our employee table:

| employee_id | name    | manager_id |
| ----------- | ------- | ---------- |
| 1           | Ravi    | NULL       |
| 2           | Priya   | 1          |
| 3           | Karthik | 1          |
| 4           | Ananya  | 2          |
| 5           | Rahul   | 3          |

Here `manager_id` refers to another employee's `employee_id`.

We want:

| employee | manager |
| -------- | ------- |
| Priya    | Ravi    |
| Karthik  | Ravi    |
| Ananya   | Priya   |
| Rahul    | Karthik |

We need to join `employees` with itself.

```
SELECT
    e.name AS employee,
    m.name AS manager
FROM employees e
LEFT JOIN employees m
    ON e.manager_id = m.employee_id;
```

Why do we use aliases?

- `e` represents the employee.
- `m` represents the manager.

Both are the same physical table, but they play different roles in the query.

Ravi has no manager, so the LEFT JOIN preserves Ravi with a NULL manager.

### **Self-join applications**

- Employee and manager relationships.
- Compare two products from the same table.
- Find users who share a property.
- Compare current and previous records.
- Find pairs of employees in the same department.

### **Ordered self-joins for unique combinations**

Suppose you want every unique pair of employees in the same department.

```
SELECT
    e1.name AS employee_1,
    e2.name AS employee_2,
    e1.department_id
FROM employees e1
JOIN employees e2
    ON e1.department_id = e2.department_id
   AND e1.employee_id < e2.employee_id;
```

Why `e1.employee_id < e2.employee_id`?

Without it, we could get:

- Ravi, Priya
- Priya, Ravi

These are the same pair in reverse order.

The `<` condition ensures:

- No employee is paired with themselves.
- Each pair appears only once.

### **Consecutive-day comparisons**

Suppose a `logins` table contains:

| user_id | login_date |
| ------- | ---------- |
| 1       | 2026-12-10 |
| 1       | 2026-12-11 |
| 1       | 2026-12-13 |

Find pairs of consecutive login days:

```
SELECT
    a.user_id,
    a.login_date AS first_day,
    b.login_date AS next_day
FROM logins a
JOIN logins b
    ON a.user_id = b.user_id
   AND b.login_date = a.login_date + 1;
```

Result:

| user_id | first_day  | next_day   |
| ------- | ---------- | ---------- |
| 1       | 2026-12-10 | 2026-12-11 |

This pattern is useful for consecutive-day and ordered-record problems.

## **2.1.5 Anti-joins**

An anti-join finds rows in one table that have no matching row in another table.

Example:

Find customers who never placed an order.

Our customers table contains David, but David has no order.

### **Method 1: LEFT JOIN + IS NULL**

```
SELECT
    c.customer_id,
    c.name
FROM customers c
LEFT JOIN orders o
    ON c.customer_id = o.customer_id
WHERE o.order_id IS NULL;
```

How it works:

1. Start with all customers.
2. Match their orders.
3. Customers without orders get NULL in the order columns.
4. Filter for rows where `order_id IS NULL`.

Result:

| customer_id | name  |
| ----------- | ----- |
| 103         | Meera |
| 104         | David |

Meera is included because our `orders` sample doesn't contain an order for customer 103 either.

### **Method 2: NOT EXISTS**

```
SELECT
    c.customer_id,
    c.name
FROM customers c
WHERE NOT EXISTS (
    SELECT 1
    FROM orders o
    WHERE o.customer_id = c.customer_id
);
```

This gives the same answer.

### **Which should you use?**

Both are useful.

- `LEFT JOIN ... WHERE right_table.id IS NULL` is a common anti-join pattern.
- `NOT EXISTS` expresses the requirement directly: no matching row exists.

For anti-joins, use a right-side column that is guaranteed non-NULL when a matching row exists, usually its primary key.

## **2.1.6 ON vs WHERE — the important LEFT JOIN trap**

Very common interview question

This is one of the most important join concepts.

Consider:

```
SELECT
    d.department_name,
    e.name
FROM departments d
LEFT JOIN employees e
    ON d.department_id = e.department_id
WHERE e.salary > 60000;
```

What happens to Finance?

It has no employee, so the joined employee columns are NULL.

The condition:

```
e.salary > 60000
```

becomes UNKNOWN.

WHERE removes that row.

The query effectively behaves like an INNER JOIN for this condition.

### **How to preserve every department**

Move the salary condition into `ON`:

```
SELECT
    d.department_name,
    e.name
FROM departments d
LEFT JOIN employees e
    ON d.department_id = e.department_id
   AND e.salary > 60000;
```

Now all departments remain.

Finance appears with NULL employee information.

### **What's the difference?**

**ON** decides which right-side rows match the left-side rows.

**WHERE** filters the resulting rows after the join.

For a LEFT JOIN, this distinction is critical.

| Condition location       | Effect                                     |
| ------------------------ | ------------------------------------------ |
| `ON e.salary > 60000`    | Preserves all left-side departments        |
| `WHERE e.salary > 60000` | Removes rows without a qualifying employee |

Remember this:

> If you want to preserve unmatched rows in a LEFT JOIN, be careful about placing right-table conditions in WHERE.

## **2.1.7 COUNT(\*) vs COUNT(right_table.id) after LEFT JOIN**

Consider this query:

```
SELECT
    d.department_name,
    COUNT(*)
FROM departments d
LEFT JOIN employees e
    ON d.department_id = e.department_id
GROUP BY d.department_name;
```

For Finance, the LEFT JOIN still creates one output row with NULL employee columns.

Therefore, `COUNT(*)` returns 1 for Finance.

But perhaps you want the number of actual employees.

Use:

```
SELECT
    d.department_name,
    COUNT(e.employee_id) AS employee_count
FROM departments d
LEFT JOIN employees e
    ON d.department_id = e.department_id
GROUP BY d.department_name;
```

Why?

- `COUNT(*)` counts every joined row.
- `COUNT(e.employee_id)` counts only non-NULL employee IDs.

Result:

| department_name | employee_count |
| --------------- | -------------- |
| Engineering     | 2              |
| HR              | 2              |
| Sales           | 1              |
| Finance         | 0              |

**Interview takeaway:** When counting matching records after a LEFT JOIN, usually count the right-side primary key, not `*`.

# **Topic 2.2 — Grouping, aggregation and relational division**

Now let's move from combining tables to calculating useful information from them.

Imagine a company wants to know:

- How many employees are in each department?
- What is the average salary per department?
- Which department has the highest total salary?
- How many male and female employees are there?
- Which customers purchased every product in a category?

These are aggregation problems.

## **2.2.1 Aggregate functions**

Aggregate functions take multiple rows and calculate one result.

| Function  | Purpose              |
| --------- | -------------------- |
| `COUNT()` | Count rows or values |
| `SUM()`   | Calculate total      |
| `AVG()`   | Calculate average    |
| `MIN()`   | Find minimum         |
| `MAX()`   | Find maximum         |

Example:

```
SELECT
    COUNT(*) AS total_employees,
    SUM(salary) AS total_salary,
    AVG(salary) AS average_salary,
    MIN(salary) AS minimum_salary,
    MAX(salary) AS maximum_salary
FROM employees;
```

This returns one row containing five calculated values.

Remember from Part 1:

- `COUNT(*)` counts all rows.
- `COUNT(column)` counts non-NULL values.
- `SUM`, `AVG`, `MIN` and `MAX` ignore NULL inputs.

## **2.2.2 GROUP BY — grouping records**

Suppose you want the number of employees in each department.

Without GROUP BY, `COUNT(*)` counts the whole table.

With GROUP BY, PostgreSQL creates separate groups for each department.

```
SELECT
    department_id,
    COUNT(*) AS employee_count
FROM employees
GROUP BY department_id;
```

Result:

| department_id | employee_count |
| ------------- | -------------- |
| 10            | 2              |
| 20            | 2              |
| 30            | 1              |

Think of it like this:

**Original employee rows**

Five records

Ravi — 10

Priya — 10

Karthik — 20

Ananya — 20

Rahul — 30

**GROUP BY department_id**

**10**

# **2**

Employees

**20**

# **2**

Employees

**30**

# **1**

Employee

### **Average salary per department**

```
SELECT
    department_id,
    AVG(salary) AS average_salary
FROM employees
GROUP BY department_id;
```

Result:

| department_id | average_salary |
| ------------- | -------------- |
| 10            | 80000          |
| 20            | 70000          |
| 30            | 50000          |

### **GROUP BY with multiple columns**

You can group using more than one column.

Suppose you have a `sales` table:

| region | product | amount |
| ------ | ------- | ------ |
| South  | Laptop  | 50000  |
| South  | Mouse   | 1000   |
| North  | Laptop  | 45000  |
| South  | Laptop  | 60000  |

You want sales totals for each region and product.

```
SELECT
    region,
    product,
    SUM(amount) AS total_sales
FROM sales
GROUP BY region, product;
```

Result:

| region | product | total_sales |
| ------ | ------- | ----------- |
| South  | Laptop  | 110000      |
| South  | Mouse   | 1000        |
| North  | Laptop  | 45000       |

Each unique combination becomes one group.

**Important rule:** In PostgreSQL, a selected column that isn't aggregated generally needs to be included in `GROUP BY`, unless it is functionally dependent on a grouped primary key in a way PostgreSQL recognizes.

## **2.2.3 WHERE vs HAVING**

You already learned this in Part 1. Let's apply it to a business problem.

Question:

Find departments whose average salary is greater than ₹60,000.

```
SELECT
    department_id,
    AVG(salary) AS average_salary
FROM employees
GROUP BY department_id
HAVING AVG(salary) > 60000;
```

Why HAVING?

Because we are filtering groups based on their average salary.

Now suppose we want the average salary of employees who earn more than ₹50,000, grouped by department.

```
SELECT
    department_id,
    AVG(salary) AS average_salary
FROM employees
WHERE salary > 50000
GROUP BY department_id;
```

Here WHERE is correct because we are filtering individual employee rows before calculating the average.

You can use both:

```
SELECT
    department_id,
    AVG(salary) AS average_salary
FROM employees
WHERE salary > 50000
GROUP BY department_id
HAVING AVG(salary) > 60000;
```

Processing:

1. WHERE removes employees earning 50,000 or less.
2. GROUP BY creates department groups.
3. AVG calculates each group's average.
4. HAVING keeps only groups whose average exceeds 60,000.

## **2.2.4 Conditional aggregation**

Very useful interview pattern

Conditional aggregation means calculating different counts or totals based on conditions.

Suppose you have a `users` table:

| user_id | gender | status   |
| ------- | ------ | -------- |
| 1       | Male   | Active   |
| 2       | Female | Active   |
| 3       | Male   | Inactive |
| 4       | Female | Active   |
| 5       | Male   | Active   |

Question: Count male and female users in one query.

### **Method 1: SUM + CASE**

```
SELECT
    SUM(CASE WHEN gender = 'Male' THEN 1 ELSE 0 END)
        AS male_count,

    SUM(CASE WHEN gender = 'Female' THEN 1 ELSE 0 END)
        AS female_count
FROM users;
```

Result:

| male_count | female_count |
| ---------- | ------------ |
| 3          | 2            |

How does it work?

For every row:

- If gender is Male, the first CASE produces 1.
- Otherwise, it produces 0.
- The second CASE does the opposite.
- SUM adds the results.

### **Method 2: PostgreSQL FILTER**

PostgreSQL provides a more direct syntax:

```
SELECT
    COUNT(*) FILTER (WHERE gender = 'Male') AS male_count,
    COUNT(*) FILTER (WHERE gender = 'Female') AS female_count
FROM users;
```

Both approaches give the same result for this data.

### **Conditional aggregation with GROUP BY**

Suppose you want active and inactive users in each department:

```
SELECT
    department_id,
    COUNT(*) FILTER (WHERE status = 'Active') AS active_users,
    COUNT(*) FILTER (WHERE status = 'Inactive') AS inactive_users
FROM users
GROUP BY department_id;
```

The same idea works with sales, transactions and payments.

For example:

```
SELECT
    COUNT(*) FILTER (WHERE status = 'SUCCESS') AS successful,
    COUNT(*) FILTER (WHERE status = 'FAILED') AS failed,
    COUNT(*) AS total
FROM transactions;
```

**When to use it:** When a question asks for multiple conditional counts, sums or averages in one result.

## **2.2.5 COUNT(DISTINCT ...)**

Sometimes you want to count unique values, not all records.

Example: A customer may have purchased the same product multiple times.

```
SELECT COUNT(DISTINCT product_id)
FROM purchases;
```

This counts the number of different products purchased.

You can combine it with grouping:

```
SELECT
    customer_id,
    COUNT(DISTINCT product_id) AS unique_products
FROM purchases
GROUP BY customer_id;
```

Result:

| customer_id | unique_products |
| ----------- | --------------- |
| 101         | 2               |
| 102         | 1               |
| 103         | 3               |

In PostgreSQL, `COUNT(DISTINCT column)` ignores NULL values.

## **2.2.6 Calculating ratios, percentages and averages**

These calculations appear frequently in analytics and interviews.

### **Example: Success percentage**

```
SELECT
    COUNT(*) FILTER (WHERE status = 'SUCCESS') * 100.0
    / NULLIF(COUNT(*), 0) AS success_percentage
FROM transactions;
```

### **Example: Average order value**

```
SELECT
    AVG(amount) AS average_order_value
FROM orders;
```

### **Example: Percentage of active users**

```
SELECT
    COUNT(*) FILTER (WHERE status = 'Active') * 100.0
    / NULLIF(COUNT(*), 0) AS active_percentage
FROM users;
```

### **Example: Percentage of each department's employees**

```
SELECT
    department_id,
    COUNT(*) AS department_count,
    COUNT(*) * 100.0 /
        (SELECT COUNT(*) FROM employees) AS employee_percentage
FROM employees
GROUP BY department_id;
```

This gives the percentage of all employees belonging to each department.

Notice the subquery inside the calculation. We'll understand subqueries shortly.

## **2.2.7 ONLY_FULL_GROUP_BY in MySQL**

This topic is about a difference between PostgreSQL and MySQL.

Consider:

```
SELECT
    department_id,
    name,
    AVG(salary)
FROM employees
GROUP BY department_id;
```

What's wrong?

Each department has multiple employees, so which employee name should be displayed for that department?

There is no single obvious answer.

PostgreSQL rejects this query unless it can establish an applicable functional dependency.

MySQL's `ONLY_FULL_GROUP_BY` SQL mode also rejects ambiguous grouped queries. It is enabled by default in modern MySQL configurations.

You should write:

```
SELECT
    department_id,
    AVG(salary)
FROM employees
GROUP BY department_id;
```

Or, if you want names too, decide what name you actually need:

```
SELECT
    department_id,
    STRING_AGG(name, ', ') AS employee_names,
    AVG(salary) AS average_salary
FROM employees
GROUP BY department_id;
```

Here `STRING_AGG()` combines the names into one string.

### **Functional dependency**

A functional dependency means one attribute determines another.

For example:

\\[ employee\\\_id \rightarrow name \\]

Because `employee_id` is a primary key, it uniquely identifies an employee and therefore determines their name.

PostgreSQL recognizes certain functional dependencies when grouping by a table's primary key.

For example:

```
SELECT
    employee_id,
    name,
    salary
FROM employees
GROUP BY employee_id;
```

This is valid in PostgreSQL because `employee_id` is the primary key and determines the other columns of that table.

**Interview takeaway:** Don't select arbitrary non-aggregated columns in a grouped query. Every output column should have a clear grouping or aggregation meaning.

## **2.2.8 Relational division — customers who bought every required product**

Advanced problem-solving pattern

This is a little different from ordinary aggregation.

Suppose we have:

**Required products**

| product_id |
| ---------- |
| 1          |
| 2          |

**Purchases**

| customer_id | product_id |
| ----------- | ---------- |
| 101         | 1          |
| 101         | 2          |
| 102         | 1          |
| 103         | 1          |
| 103         | 2          |
| 103         | 3          |

Question:

**Find customers who purchased every required product.**

Customer 101 purchased both 1 and 2.

Customer 103 also purchased both 1 and 2 (and additionally product 3).

Customer 102 purchased only product 1.

Therefore, answer: 101 and 103.

This type of problem is called relational division.

### **Method 1: GROUP BY + HAVING**

```
SELECT
    customer_id
FROM purchases
WHERE product_id IN (1, 2)
GROUP BY customer_id
HAVING COUNT(DISTINCT product_id) = 2;
```

Why does it work?

1. Filter purchases to products 1 and 2.
2. Group purchases by customer.
3. Count distinct products per customer.
4. Keep customers who purchased both.

### **What if the required products are in another table?**

Suppose:

```
required_products(product_id)
```

Now we don't want to hardcode the number 2.

```
SELECT
    p.customer_id
FROM purchases p
JOIN required_products r
    ON p.product_id = r.product_id
GROUP BY p.customer_id
HAVING COUNT(DISTINCT p.product_id) = (
    SELECT COUNT(*)
    FROM required_products
);
```

This assumes `required_products.product_id` is unique and that `purchases` has at most one row per customer/product pair, as in our sample schema.

### **Method 2: Double NOT EXISTS**

This is a more general logical expression.

"Find a customer for whom there is no required product that they have not purchased."

```
SELECT c.customer_id
FROM customers c
WHERE NOT EXISTS (
    SELECT 1
    FROM required_products r
    WHERE NOT EXISTS (
        SELECT 1
        FROM purchases p
        WHERE p.customer_id = c.customer_id
          AND p.product_id = r.product_id
    )
);
```

Read it slowly:

- For each customer, look at every required product.
- Check whether the customer has purchased that product.
- If any required product is missing, reject the customer.
- If no required product is missing, return the customer.

This is one of the most useful ways to understand relational division.

**Where does it appear?**

- Customers who purchased all products in a category.
- Users who completed every required course.
- Employees who possess every required skill.
- Students who passed all required subjects.
- Customers who used every required service.

# **Topic 2.3 — Set operations**

Joins combine columns from related tables.

Set operations combine the results of separate queries, usually by stacking or comparing rows.

Consider two tables:

**online_customers**

| customer_id |
| ----------- |
| 101         |
| 102         |
| 103         |

**store_customers**

| customer_id |
| ----------- |
| 102         |
| 103         |
| 104         |

We want to combine or compare their customer IDs.

## **2.3.1 UNION**

`UNION` combines the results of two queries and removes duplicate rows.

```
SELECT customer_id
FROM online_customers

UNION

SELECT customer_id
FROM store_customers;
```

Result:

| customer_id |
| ----------- |
| 101         |
| 102         |
| 103         |
| 104         |

IDs 102 and 103 appear only once.

Think of UNION as:

**Combine + remove duplicates.**

## **2.3.2 UNION ALL**

`UNION ALL` combines results but keeps duplicates.

```
SELECT customer_id
FROM online_customers

UNION ALL

SELECT customer_id
FROM store_customers;
```

Result contains six rows:

| customer_id |
| ----------- |
| 101         |
| 102         |
| 103         |
| 102         |
| 103         |
| 104         |

The duplicates are retained.

### **UNION vs UNION ALL**

| UNION                                  | UNION ALL                                   |
| -------------------------------------- | ------------------------------------------- |
| Removes duplicate rows                 | Keeps duplicate rows                        |
| Usually requires duplicate elimination | Avoids duplicate elimination                |
| Useful when you need unique results    | Often faster when duplicates are acceptable |

**Practical advice:** Prefer `UNION ALL` when you do not need duplicate removal. Don't pay the cost of removing duplicates unnecessarily.

## **2.3.3 INTERSECT**

`INTERSECT` returns rows that appear in both query results.

```
SELECT customer_id
FROM online_customers

INTERSECT

SELECT customer_id
FROM store_customers;
```

Result:

| customer_id |
| ----------- |
| 102         |
| 103         |

These customers appear in both tables.

## **2.3.4 EXCEPT**

`EXCEPT` returns rows from the first query that do not appear in the second query.

```
SELECT customer_id
FROM online_customers

EXCEPT

SELECT customer_id
FROM store_customers;
```

Result:

| customer_id |
| ----------- |
| 101         |

Customer 101 appears online but not in the store list.

In PostgreSQL, `EXCEPT ALL` is also available to preserve duplicate-count differences.

## **2.3.5 Important rules for set operations**

The two queries must have:

1. The same number of output columns.
2. Compatible data types in corresponding positions.
3. Columns in the same logical order.

Invalid example:

```
SELECT customer_id, name
FROM online_customers

UNION

SELECT customer_id
FROM store_customers;
```

The first query has two columns; the second has one.

Also, the final `ORDER BY` applies to the combined result:

```
SELECT customer_id
FROM online_customers

UNION

SELECT customer_id
FROM store_customers

ORDER BY customer_id;
```

### **When to use which?**

| Requirement                              | Operation   |
| ---------------------------------------- | ----------- |
| Combine two lists and remove duplicates  | `UNION`     |
| Combine two lists and retain duplicates  | `UNION ALL` |
| Find common rows                         | `INTERSECT` |
| Find rows in first result but not second | `EXCEPT`    |

# **Topic 2.4 — Subqueries and CTEs**

Now we reach a very important part of SQL problem solving.

Sometimes one query is not enough to express the problem clearly.

You may need to calculate something first and use that result in another query.

That's where subqueries and CTEs help.

## **2.4.1 What is a subquery?**

A subquery is a query written inside another SQL query.

Example:

Find employees who earn more than the average salary.

First, we need the average salary:

```
SELECT AVG(salary)
FROM employees;
```

Then we need employees earning more than that average.

We can combine both operations into one query:

```
SELECT *
FROM employees
WHERE salary > (
    SELECT AVG(salary)
    FROM employees
);
```

The inner query calculates the average salary.

The outer query finds employees whose salary is higher than that value.

Think of it as:

**Step 1 — Inner query**

`SELECT AVG(salary) FROM employees`

# **70,000**

Illustrative average from our sample

**Step 2 — Outer query**

`SELECT * FROM employees WHERE salary > 70000`

Return employees earning above the average

Subqueries can appear in `WHERE`, `FROM`, `SELECT` and other places.

## **2.4.2 Non-correlated subqueries**

A non-correlated subquery does not refer to columns from the outer query.

Example:

```
SELECT *
FROM employees
WHERE salary > (
    SELECT AVG(salary)
    FROM employees
);
```

The inner query can execute independently.

It doesn't need any information from an individual row in the outer query.

Another example: Find employees working in Engineering.

```
SELECT *
FROM employees
WHERE department_id IN (
    SELECT department_id
    FROM departments
    WHERE department_name = 'Engineering'
);
```

The inner query returns department ID 10.

The outer query finds employees belonging to department 10.

## **2.4.3 Correlated subqueries**

A correlated subquery refers to a column from the outer query.

Example:

Find employees who earn more than the average salary of their own department.

```
SELECT
    e.name,
    e.department_id,
    e.salary
FROM employees e
WHERE e.salary > (
    SELECT AVG(e2.salary)
    FROM employees e2
    WHERE e2.department_id = e.department_id
);
```

Focus on:

```
WHERE e2.department_id = e.department_id
```

The inner query uses `e.department_id` from the outer query.

For each outer employee:

1. Find the average salary in that employee's department.
2. Compare the employee's salary with that average.
3. Return the employee if their salary is higher.

This is a correlated subquery.

### **Non-correlated vs correlated**

| Non-correlated                        | Correlated                                    |
| ------------------------------------- | --------------------------------------------- |
| Doesn't reference outer query columns | References outer query columns                |
| Can execute independently             | Depends on the current outer row              |
| Often used for one common value/list  | Often used for per-row checks or calculations |

Important: This describes the logical relationship. PostgreSQL's optimizer may transform either query, so don't assume a correlated subquery must physically execute separately for every row.

## **2.4.4 Scalar subqueries**

A scalar subquery returns exactly one value: one row and one column.

Example:

```
SELECT
    name,
    salary,
    (SELECT AVG(salary) FROM employees) AS company_average
FROM employees;
```

The inner query returns one value, and PostgreSQL includes it beside each employee.

A scalar subquery must not return more than one row. If it does, PostgreSQL raises an error.

If it returns zero rows, its scalar value is NULL.

## **2.4.5 Multi-row subqueries**

A subquery can return multiple values.

Example:

```
SELECT *
FROM employees
WHERE department_id IN (
    SELECT department_id
    FROM departments
    WHERE department_name IN ('Engineering', 'HR')
);
```

The inner query returns multiple department IDs.

`IN` checks whether the employee's department is among them.

Other useful operators:

- `IN`
- `EXISTS`
- `ANY`
- `ALL`

We'll understand them next.

## **2.4.6 IN, EXISTS and NOT EXISTS**

### **IN**

Checks whether a value exists in a returned list.

```
SELECT *
FROM employees
WHERE department_id IN (
    SELECT department_id
    FROM departments
    WHERE department_name = 'Engineering'
);
```

### **EXISTS**

Checks whether the subquery returns at least one row.

Find customers who have placed at least one order:

```
SELECT
    c.customer_id,
    c.name
FROM customers c
WHERE EXISTS (
    SELECT 1
    FROM orders o
    WHERE o.customer_id = c.customer_id
);
```

### **Why SELECT 1?**

Inside EXISTS, we only care whether a row exists.

The actual selected value doesn't matter.

These would also work:

```
SELECT *
```

or

```
SELECT o.order_id
```

But `SELECT 1` communicates the intention clearly.

### **NOT EXISTS**

Find customers who have not placed an order:

```
SELECT
    c.customer_id,
    c.name
FROM customers c
WHERE NOT EXISTS (
    SELECT 1
    FROM orders o
    WHERE o.customer_id = c.customer_id
);
```

### **EXISTS vs IN**

| IN                                        | EXISTS                                    |
| ----------------------------------------- | ----------------------------------------- |
| Checks whether a value is in a result set | Checks whether a matching row exists      |
| Natural for membership conditions         | Natural for correlated existence checks   |
| `NOT IN` can have NULL pitfalls           | `NOT EXISTS` avoids that specific problem |

Neither is always faster. The optimizer may produce similar plans.

**Practical rule:** Use whichever expresses the requirement clearly, but be especially careful with `NOT IN` if NULLs are possible.

## **2.4.7 ANY and ALL**

These are comparison operators used with a subquery or array.

### **ANY**

The comparison needs to be true for at least one value.

Example:

Find employees whose salary is greater than at least one salary in department 20.

```
SELECT *
FROM employees
WHERE salary > ANY (
    SELECT salary
    FROM employees
    WHERE department_id = 20
);
```

Think:

> Is this employee's salary greater than at least one salary returned by the subquery?

`SOME` is a synonym for `ANY`.

### **ALL**

The comparison must be true for every value.

Find employees whose salary is greater than every salary in department 20:

```
SELECT *
FROM employees
WHERE salary > ALL (
    SELECT salary
    FROM employees
    WHERE department_id = 20
);
```

Think:

> Is this employee's salary greater than every salary returned by the subquery?

### **ANY vs ALL**

| ANY                                        | ALL                                         |
| ------------------------------------------ | ------------------------------------------- |
| At least one comparison is true            | Every comparison is true                    |
| Similar to a logical OR across comparisons | Similar to a logical AND across comparisons |

For example, if the values are 50,000 and 80,000:

- `salary > ANY (...)` means salary greater than 50,000.
- `salary > ALL (...)` means salary greater than 80,000.

NULLs and empty subquery results have special three-valued logic rules, so don't assume these operators always behave like a simple comparison to the minimum or maximum.

## **2.4.8 Subqueries in SELECT**

You can use a scalar subquery inside the SELECT list.

Example:

```
SELECT
    name,
    salary,
    (SELECT AVG(salary) FROM employees) AS average_salary
FROM employees;
```

Every employee row displays the overall average salary.

Another example: Show each customer and their number of orders.

```
SELECT
    c.customer_id,
    c.name,
    (
        SELECT COUNT(*)
        FROM orders o
        WHERE o.customer_id = c.customer_id
    ) AS order_count
FROM customers c;
```

This is a correlated scalar subquery.

For each customer, it calculates their order count.

## **2.4.9 Subqueries in FROM**

A subquery in the FROM clause is also called a derived table.

Example:

Find departments whose average salary exceeds 60,000.

```
SELECT *
FROM (
    SELECT
        department_id,
        AVG(salary) AS avg_salary
    FROM employees
    GROUP BY department_id
) AS department_stats
WHERE avg_salary > 60000;
```

The inner query produces a temporary result.

The outer query filters that result.

In PostgreSQL, the derived table must have an alias, here `department_stats`.

## **2.4.10 CTE — Common Table Expression**

Important for readable SQL

A CTE is a named query result defined using `WITH`.

Instead of writing a nested query inside another query, you give the intermediate result a name.

Example:

```
WITH department_stats AS (
    SELECT
        department_id,
        AVG(salary) AS avg_salary
    FROM employees
    GROUP BY department_id
)
SELECT *
FROM department_stats
WHERE avg_salary > 60000;
```

Read it as:

1. Create a temporary named result called `department_stats`.
2. Store the result of the inner query for use in the main statement.
3. Select from that named result.

A CTE exists only for the statement in which it is defined. It is not automatically a permanent table.

### **Why use CTEs?**

They make complex queries easier to understand.

Imagine a business query requires:

1. Calculate monthly sales.
2. Calculate each month's average.
3. Find months above the average.

You can give each step a separate CTE instead of writing one enormous nested query.

## **2.4.11 Multiple chained CTEs**

You can define multiple CTEs in one query.

Example:

```
WITH department_stats AS (
    SELECT
        department_id,
        AVG(salary) AS avg_salary,
        COUNT(*) AS employee_count
    FROM employees
    GROUP BY department_id
),
high_salary_departments AS (
    SELECT *
    FROM department_stats
    WHERE avg_salary > 60000
)
SELECT *
FROM high_salary_departments;
```

Here:

- First CTE: calculates department statistics.
- Second CTE: filters high-average-salary departments.
- Final query: returns the filtered result.

Think of chained CTEs as steps in a pipeline.

**CTE pipeline**

**employees**

Original data

**department_stats**

Average salary and employee count

**high_salary_departments**

Keep departments above the threshold

Final result

## **2.4.12 CTE vs subquery**

Both can solve many of the same problems.

Subquery:

```
SELECT *
FROM (
    SELECT
        department_id,
        AVG(salary) AS avg_salary
    FROM employees
    GROUP BY department_id
) AS stats
WHERE avg_salary > 60000;
```

CTE:

```
WITH stats AS (
    SELECT
        department_id,
        AVG(salary) AS avg_salary
    FROM employees
    GROUP BY department_id
)
SELECT *
FROM stats
WHERE avg_salary > 60000;
```

Both are valid.

| Subquery                                   | CTE                           |
| ------------------------------------------ | ----------------------------- |
| Nested inside another query                | Named using WITH              |
| Useful for small intermediate steps        | Useful for multi-step queries |
| Can become hard to read when deeply nested | Often easier to organize      |
| Can be correlated                          | Can reference earlier CTEs    |

**Important:** A CTE is not automatically faster than a subquery. Choose it primarily for clarity unless you have a performance reason to do otherwise.

## **2.4.13 PostgreSQL CTE inlining and MATERIALIZED**

This is a slightly advanced topic, but it is part of your syllabus.

PostgreSQL can sometimes fold a CTE into the surrounding query, allowing the optimizer to optimize the combined query.

For example:

```
WITH stats AS (
    SELECT *
    FROM employees
)
SELECT *
FROM stats
WHERE department_id = 10;
```

PostgreSQL may optimize this similarly to:

```
SELECT *
FROM employees
WHERE department_id = 10;
```

This is called CTE inlining or folding.

### **MATERIALIZED**

You can ask PostgreSQL to materialize a CTE:

```
WITH stats AS MATERIALIZED (
    SELECT
        department_id,
        AVG(salary) AS avg_salary
    FROM employees
    GROUP BY department_id
)
SELECT *
FROM stats;
```

Materialization means PostgreSQL computes the CTE result separately rather than folding it into the surrounding query.

### **NOT MATERIALIZED**

```
WITH stats AS NOT MATERIALIZED (
    SELECT *
    FROM employees
)
SELECT *
FROM stats
WHERE department_id = 10;
```

This requests folding where possible.

Use these options when you understand the query plan and have a reason. Materialization can help avoid repeated computation in some cases, but it can also prevent useful optimizations.

## **2.4.14 When is a temporary table and index better?**

A CTE is scoped to one SQL statement.

A temporary table can be useful when you need to:

- Reuse an intermediate result across multiple statements.
- Create an index on the intermediate data.
- Inspect or modify intermediate rows.
- Break a large process into multiple stages.

Example:

```
CREATE TEMP TABLE department_stats AS
SELECT
    department_id,
    AVG(salary) AS avg_salary
FROM employees
GROUP BY department_id;
```

Create an index if you need to access the temporary result efficiently:

```
CREATE INDEX idx_temp_department
ON department_stats(department_id);
```

Use it:

```
SELECT *
FROM department_stats
WHERE department_id = 10;
```

The temporary table normally exists for the current database session and can be configured to drop at transaction commit.

For a one-off readable query, a CTE is usually simpler. For multi-step workflows or reusable intermediate results, a temporary table may be more appropriate.

## **2.4.15 Tie-safe maximum queries**

Important interview pattern

Suppose a company has projects in different villages.

**projects**

| project_id | village | funding |
| ---------- | ------- | ------- |
| 1          | A       | 100000  |
| 2          | A       | 150000  |
| 3          | A       | 150000  |
| 4          | B       | 90000   |
| 5          | B       | 120000  |

Question:

Find the project or projects with maximum funding in each village, including ties.

For village A, both projects 2 and 3 have the maximum funding.

For village B, project 5 has the maximum funding.

### **Incorrect approach: Arbitrarily choosing one row**

```
SELECT *
FROM projects
ORDER BY funding DESC
LIMIT 1;
```

This returns just one overall project, not the maximum for every village.

Even if you sort inside groups or choose one row per village using a single-row selection, you may lose ties.

### **Correct approach: Correlated MAX subquery**

```
SELECT *
FROM projects p
WHERE funding = (
    SELECT MAX(p2.funding)
    FROM projects p2
    WHERE p2.village = p.village
);
```

How does it work?

For every project:

1. Find the maximum funding in that project's village.
2. Compare the project's funding with that maximum.
3. Return it if they are equal.

Result:

| project_id | village | funding |
| ---------- | ------- | ------- |
| 2          | A       | 150000  |
| 3          | A       | 150000  |
| 5          | B       | 120000  |

The key idea is:

**Use&#x20;**`= MAX(...)`**&#x20;when all rows tied for the maximum should be returned.**

We'll learn ranking functions as another solution in Part 3.

## **2.4.16 Tree node classification — Root, Inner and Leaf**

This is a common SQL interview-style problem.

Imagine a table:

**tree**

| id | pid  |
| -- | ---- |
| 1  | NULL |
| 2  | 1    |
| 3  | 1    |
| 4  | 2    |
| 5  | 2    |

Here:

- `id` represents a node.
- `pid` represents its parent ID.
- NULL parent means the node is the root.

The tree looks like:

**1**

Root

**2**

Inner

4

5

Leaf nodes

**3**

Leaf

No children

Definitions:

- Root: node whose parent is NULL.
- Inner: node that has at least one child.
- Leaf: node that has no children and is not the root.

SQL:

```
SELECT
    t.id,
    CASE
        WHEN t.pid IS NULL THEN 'Root'
        WHEN EXISTS (
            SELECT 1
            FROM tree child
            WHERE child.pid = t.id
        ) THEN 'Inner'
        ELSE 'Leaf'
    END AS node_type
FROM tree t
ORDER BY t.id;
```

Result:

| id | node_type |
| -- | --------- |
| 1  | Root      |
| 2  | Inner     |
| 3  | Leaf      |
| 4  | Leaf      |
| 5  | Leaf      |

Why does the order of the CASE conditions matter?

The root node may have children, but it must still be classified as Root.

Therefore, check `pid IS NULL` first.

Then check whether the node has children.

If neither condition applies, it is a Leaf.

This pattern uses:

- `CASE WHEN`.
- `IS NULL`.
- `EXISTS`.
- A correlated subquery.

# **Part 2 problem-solving questions**

Now let's solve all 10 questions from your syllabus.

The goal is to learn how to translate an English problem into SQL.

## **Problem 1 — Find employees and their manager names**

**Question:** Display each employee's name and their manager's name.

We have a self-referencing relationship:

\- Employee's `manager_id` points to another employee's `employee_id`.

Solution:

```
SELECT
    e.name AS employee_name,
    m.name AS manager_name
FROM employees e
LEFT JOIN employees m
    ON e.manager_id = m.employee_id;
```

Why LEFT JOIN?

Because Ravi has no manager, but we still want to display Ravi.

Result:

| employee_name | manager_name |
| ------------- | ------------ |
| Ravi          | NULL         |
| Priya         | Ravi         |
| Karthik       | Ravi         |
| Ananya        | Priya        |
| Rahul         | Karthik      |

Concepts: Self-join, aliases, LEFT JOIN.

## **Problem 2 — Find users who never made a purchase**

**Question:** Find customers who do not have any orders.

Solution:

```
SELECT
    c.customer_id,
    c.name
FROM customers c
WHERE NOT EXISTS (
    SELECT 1
    FROM orders o
    WHERE o.customer_id = c.customer_id
);
```

Result:

| customer_id | name  |
| ----------- | ----- |
| 103         | Meera |
| 104         | David |

Concepts: Correlated subquery, NOT EXISTS, anti-join.

## **Problem 3 — Find departments with more than five employees**

```
SELECT
    department_id,
    COUNT(*) AS employee_count
FROM employees
GROUP BY department_id
HAVING COUNT(*) > 5;
```

Why HAVING?

Because we're checking the employee count after grouping.

Our small sample doesn't have a department with more than five employees, but the query works for a larger dataset.

Concepts: GROUP BY, COUNT, HAVING.

## **Problem 4 — Find the average salary in each department**

```
SELECT
    department_id,
    AVG(salary) AS average_salary
FROM employees
GROUP BY department_id
ORDER BY average_salary DESC;
```

Concepts: AVG, GROUP BY, ORDER BY.

## **Problem 5 — Find customers who bought every product in a category**

**Question:** Find customers who purchased every product in the Electronics category.

Our Electronics products are:

- Laptop — ID 1.
- Mouse — ID 2.

Solution:

```
SELECT
    p.customer_id
FROM purchases p
JOIN products pr
    ON p.product_id = pr.product_id
WHERE pr.category = 'Electronics'
GROUP BY p.customer_id
HAVING COUNT(DISTINCT p.product_id) = (
    SELECT COUNT(*)
    FROM products
    WHERE category = 'Electronics'
);
```

Reasoning:

1. Join purchases to products.
2. Keep only Electronics products.
3. Group by customer.
4. Count the different Electronics products each customer purchased.
5. Compare that count with the total number of Electronics products.

Result:

| customer_id |
| ----------- |
| 101         |
| 103         |

Concepts: JOIN, GROUP BY, HAVING, COUNT DISTINCT, subquery, relational division.

## **Problem 6 — Find the maximum-funded projects in each village, retaining ties**

```
SELECT *
FROM projects p
WHERE funding = (
    SELECT MAX(p2.funding)
    FROM projects p2
    WHERE p2.village = p.village
);
```

Why does this retain ties?

Because every project with funding equal to the maximum is returned. We are not choosing an arbitrary single row.

Concepts: Correlated subquery, MAX, tie-safe selection.

## **Problem 7 — Classify tree nodes as Root, Inner or Leaf**

```
SELECT
    t.id,
    CASE
        WHEN t.pid IS NULL THEN 'Root'
        WHEN EXISTS (
            SELECT 1
            FROM tree child
            WHERE child.pid = t.id
        ) THEN 'Inner'
        ELSE 'Leaf'
    END AS node_type
FROM tree t;
```

Concepts: CASE, EXISTS, correlated subquery, self-referencing relationship.

## **Problem 8 — Find the seventh-highest salary without LIMIT, RANK, CTEs or subqueries**

There is an important ambiguity here: do we mean the seventh-highest *distinct salary* or the salary of the employee at the seventh position after sorting?

For the common interview interpretation, we'll find the seventh-highest distinct salary.

PostgreSQL supports `OFFSET` and `FETCH`, so we can write:

```
SELECT DISTINCT salary
FROM employees
ORDER BY salary DESC
OFFSET 6 ROWS
FETCH NEXT 1 ROW ONLY;
```

Why `OFFSET 6`?

Sorted distinct salaries:

| Position | Salary |
| -------- | ------ |
| 1        | 90000  |
| 2        | 80000  |
| 3        | 70000  |
| 4        | 60000  |
| 5        | 50000  |

Our sample only has five distinct salaries, so it returns no row. With at least seven distinct salaries, it returns the seventh.

This solution avoids `LIMIT`, ranking functions, CTEs and subqueries.

**Important:** If the interviewer means the seventh employee row rather than the seventh distinct salary, remove `DISTINCT`. Clarify the requirement before choosing the query.

## **Problem 9 — Join three normalized tables to produce a business report**

**Question:** Display customer name, order ID, product name and quantity.

We need:

- Customer name from `customers`.
- Order ID from `orders`.
- Product name from `products`.
- Quantity from `order_items`.

Solution:

```
SELECT
    c.name AS customer_name,
    o.order_id,
    p.product_name,
    oi.quantity
FROM customers c
JOIN orders o
    ON c.customer_id = o.customer_id
JOIN order_items oi
    ON o.order_id = oi.order_id
JOIN products p
    ON oi.product_id = p.product_id;
```

Concepts: Multi-table joins, primary and foreign keys, aliases.

## **Problem 10 — Explain why a LEFT JOIN unexpectedly behaves like an INNER JOIN**

Consider:

```
SELECT
    d.department_name,
    e.name
FROM departments d
LEFT JOIN employees e
    ON d.department_id = e.department_id
WHERE e.salary > 60000;
```

The condition in WHERE removes rows where `e.salary` is NULL.

Therefore, departments without qualifying employees disappear.

Correct if we want to preserve all departments:

```
SELECT
    d.department_name,
    e.name
FROM departments d
LEFT JOIN employees e
    ON d.department_id = e.department_id
   AND e.salary > 60000;
```

Concepts: LEFT JOIN, ON vs WHERE, NULL behavior.

# **Part 3 — Common interview mistakes**

Keep these ten mistakes in your notes.

| Mistake                                               | Correct understanding                    |
| ----------------------------------------------------- | ---------------------------------------- |
| Using INNER JOIN when unmatched rows are needed       | Use LEFT JOIN                            |
| Forgetting the join condition                         | Can create a Cartesian product           |
| Joining multiple one-to-many relationships directly   | Can multiply rows and inflate totals     |
| Putting a right-table filter in WHERE after LEFT JOIN | Can remove unmatched left rows           |
| Using `COUNT(*)` to count matches after LEFT JOIN     | Use `COUNT(right_table.primary_key)`     |
| Joining a table to itself without aliases             | Use aliases to distinguish its roles     |
| Using NOT IN when the subquery may return NULL        | Consider NOT EXISTS                      |
| Selecting non-aggregated columns without grouping     | Use GROUP BY or an appropriate aggregate |
| Using UNION when duplicates should remain             | Use UNION ALL                            |
| Using a single-row maximum selection when ties matter | Compare against `MAX()`                  |

# **Part 4 — Your practice assignment**

Try these questions yourself in PostgreSQL. The first few are straightforward; the later ones require combining concepts.

**Part 2 practice checklist**

0/10

**1. Display each employee's name with their department name.**

INNER JOIN

**2. Display all departments, including departments without employees.**

LEFT JOIN

**3. Find employees earning more than their own department's average salary.**

Correlated subquery

**4. Find customers who have never placed an order.**

NOT EXISTS

**5. Count employees in each department and show only departments with at least two employees.**

GROUP BY + HAVING

**6. Count successful and failed transactions in a single result row.**

Conditional aggregation

**7. Find customers who purchased every Electronics product.**

Relational division

**8. Find customer IDs appearing in both online_customers and store_customers.**

INTERSECT

**9. Find every unique pair of employees belonging to the same department.**

Ordered self-join

**10. Find every project tied for the highest funding in its village.**

Tie-safe MAX

# **Part 5 — Interview revision questions**

Try answering these without looking at the explanations above.

1. What is the difference between INNER JOIN and LEFT JOIN?
2. What is a self-join? Give a real-world example.
3. What is an anti-join?
4. Why can a condition in WHERE remove unmatched rows from a LEFT JOIN?
5. What is the difference between ON and WHERE?
6. Why is `COUNT(right_table.id)` useful after a LEFT JOIN?
7. What is the difference between UNION and UNION ALL?
8. What is the difference between IN and EXISTS?
9. What is a correlated subquery?
10. What is the difference between a CTE and a subquery?
11. What is relational division?
12. How do you find every row tied for the maximum value?
13. What does `ANY` mean? What does `ALL` mean?
14. What is the difference between a derived table and a CTE?
15. What is CTE materialization in PostgreSQL?

# **Part 6 — Final revision sheet**

| Topic                   | Remember this                                     |
| ----------------------- | ------------------------------------------------- |
| INNER JOIN              | Matching records only                             |
| LEFT JOIN               | All left records, matching right records          |
| RIGHT JOIN              | All right records                                 |
| FULL OUTER JOIN         | All records from both sides                       |
| CROSS JOIN              | Every possible combination                        |
| Self-join               | Join a table to itself                            |
| Anti-join               | Find records without matches                      |
| NOT EXISTS              | Useful for finding unmatched records              |
| ON                      | Defines join matching conditions                  |
| WHERE                   | Filters the joined result                         |
| COUNT(\*)               | Counts all joined rows                            |
| COUNT(right.id)         | Counts actual right-side matches                  |
| GROUP BY                | Creates groups                                    |
| HAVING                  | Filters groups                                    |
| Conditional aggregation | Uses CASE or FILTER inside aggregates             |
| COUNT DISTINCT          | Counts unique non-NULL values                     |
| Relational division     | Find entities matching every required item        |
| UNION                   | Combines and removes duplicates                   |
| UNION ALL               | Combines and preserves duplicates                 |
| INTERSECT               | Finds common rows                                 |
| EXCEPT                  | Finds rows in the first result but not the second |
| Subquery                | Query inside another query                        |
| Correlated subquery     | References the outer query                        |
| EXISTS                  | Checks whether a row exists                       |
| ANY                     | At least one comparison is true                   |
| ALL                     | Every comparison is true                          |
| CTE                     | Named intermediate query using WITH               |
| MATERIALIZED            | Computes a CTE result separately                  |
| Tie-safe maximum        | Compare values against MAX()                      |

## **How Part 2 fits into your overall SQL preparation**

You've now covered the main ways of retrieving and combining relational data:

## **SQL learning progress**

**Part 1 — Foundations**

Completed

**Part 2 — Joins and aggregation**

Current part

**Next: Part 3 — Window functions and advanced SQL problem solving**

- ROW_NUMBER, RANK and DENSE_RANK.
- Top-N per group.
- LAG and LEAD.
- Running totals and moving averages.
- Gaps and islands.
- Sessionization.
- Date series and recursive CTEs.
- Median and advanced analytical patterns.

**My recommendation:** Spend time practicing joins and subqueries. These are foundational for Part 3, and they are especially important when you work with normalized PostgreSQL databases in Spring Boot applications.

When you've completed the exercises and made your notes, tell me **"Part 2 completed"**, and we'll move to Part 3.