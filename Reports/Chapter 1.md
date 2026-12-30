# **SQL Preparation — Part 1 of 6**

## **SQL Foundations, Filtering, Clause Evaluation and NULL Logic**



Starting from fundamentals

PostgreSQL as primary dialect



**Objective:** By the end of this part, you should be able to write basic-to-intermediate SQL queries from scratch, filter records correctly, work with dates and strings, calculate percentages and durations, and avoid common `NULL`-related bugs.

We'll use PostgreSQL for examples. Most concepts also apply to MySQL, but I'll point out important differences.

### **How to approach this part**

For each topic, understand:

1. What problem does this concept solve?
2. What is the syntax?
3. How does it behave on actual data?
4. What mistakes do developers commonly make?
5. How would you use it to solve an interview-style problem?

# **0. Before SQL: Understand the environment**

## **0.1 What is a database?**

A database is an organized collection of data.

Imagine an e-commerce application. It stores information about:

- Customers
- Products
- Orders
- Payments
- Transactions

A relational database organizes much of this information into tables.

For example, an `employees` table:

| employee_id | name    | department  | salary |
| ----------- | ------- | ----------- | ------ |
| 1           | Ravi    | Engineering | 70000  |
| 2           | Priya   | HR          | 50000  |
| 3           | Karthik | Engineering | 90000  |
| 4           | Ananya  | Sales       | 60000  |

A table consists of:

- **Rows:** individual records.
- **Columns:** attributes of those records.
- **Data types:** define what kind of values columns can store.

## **0.2 SQL vs PostgreSQL**

These are not the same thing.

| SQL                                                    | PostgreSQL                                          |
| ------------------------------------------------------ | --------------------------------------------------- |
| A query language                                       | A relational database management system             |
| Defines how we communicate with relational databases   | Stores, manages and processes database data         |
| Includes commands such as `SELECT`, `INSERT`, `UPDATE` | Executes SQL queries                                |
| Has standardized syntax                                | Implements SQL with its own features and extensions |

Think of it this way:

- SQL is the language.
- PostgreSQL is the software that understands and executes that language.

Other database systems include MySQL, Oracle Database, Microsoft SQL Server and SQLite.

## **0.3 Our practice database**

We'll use a small fictional company database throughout this part.

Run the following SQL in PostgreSQL using pgAdmin or your SQL editor.

```
CREATE TABLE employees (
    employee_id INT PRIMARY KEY,
    name VARCHAR(100),
    age INT,
    department VARCHAR(50),
    salary NUMERIC(10, 2),
    email VARCHAR(150),
    joining_date DATE
);

INSERT INTO employees
(employee_id, name, age, department, salary, email, joining_date)
VALUES
(1, 'Ravi', 24, 'Engineering', 70000, 'ravi@gmail.com', '2023-01-15'),
(2, 'Priya', 27, 'HR', 50000, 'priya@gmail.com', '2022-06-10'),
(3, 'Karthik', 25, 'Engineering', 90000, NULL, '2021-03-20'),
(4, 'Ananya', 30, 'Sales', 60000, 'ananya@gmail.com', '2024-02-01'),
(5, 'Rahul', 22, 'Engineering', 45000, NULL, '2024-08-15'),
(6, 'Sneha', 28, 'HR', 75000, 'sneha@gmail.com', '2020-11-05'),
(7, 'Arjun', 35, 'Sales', 100000, 'arjun@gmail.com', '2019-07-12'),
(8, 'Meera', 26, NULL, 55000, 'meera@gmail.com', '2023-09-01');
```

Our table now has eight employees.

To see all the records:

```
SELECT *
FROM employees;
```

`*` means all columns.

To select only specific columns:

```
SELECT name, salary
FROM employees;
```

This is important: in real applications, avoid selecting every column unnecessarily. Retrieve only the data you need.

# **Topic 1.1 — SQL command families and logical query evaluation**

## **1.1.1 SQL command families**

SQL commands are commonly divided into five categories.

**1. DDL — Data Definition Language**

Used to define or change database structures.

Examples: `CREATE`, `ALTER`, `DROP`, `TRUNCATE`.

**2. DML — Data Manipulation Language**

Used to insert, update or delete records.

Examples: `INSERT`, `UPDATE`, `DELETE`.

**3. DQL — Data Query Language**

Used to retrieve data.

Example: `SELECT`.

*Note:* DQL is a common teaching classification; SQL standards don't universally treat it as a separate formal command family.

**4. DCL — Data Control Language**

Used to manage permissions.

Examples: `GRANT`, `REVOKE`.

**5. TCL — Transaction Control Language**

Used to control transactions.

Examples: `BEGIN`, `COMMIT`, `ROLLBACK`, `SAVEPOINT`.

Let's understand each with practical SQL.

### **A. DDL — defining database structures**

**CREATE**

Creates a new table.

```
CREATE TABLE departments (
    department_id INT PRIMARY KEY,
    department_name VARCHAR(100)
);
```

**ALTER**

Changes an existing table structure.

Add a new column:

```
ALTER TABLE employees
ADD COLUMN phone VARCHAR(15);
```

Change a column's data type:

```
ALTER TABLE employees
ALTER COLUMN phone TYPE VARCHAR(20);
```

Rename a column:

```
ALTER TABLE employees
RENAME COLUMN phone TO phone_number;
```

**DROP**

Deletes a database object, including its structure.

```
DROP TABLE departments;
```

After dropping the table, the table itself no longer exists.

**TRUNCATE**

Removes all rows from a table while retaining its structure.

```
TRUNCATE TABLE employees;
```



Be careful

&#x20;This removes all employee records. We won't execute it on our practice table.



Difference:

| Command                 | What happens?                 |
| ----------------------- | ----------------------------- |
| `DELETE FROM employees` | Deletes rows; can use `WHERE` |
| `TRUNCATE employees`    | Removes all rows              |
| `DROP TABLE employees`  | Removes the table itself      |

PostgreSQL's `TRUNCATE` is transactional, unlike some database systems' behavior. It also has different locking and trigger semantics from `DELETE`.

### **B. DML — manipulating records**

**INSERT**

Adds a new row.

```
INSERT INTO employees
(employee_id, name, age, department, salary)
VALUES
(9, 'Varun', 23, 'Engineering', 65000);
```

**UPDATE**

Changes existing records.

```
UPDATE employees
SET salary = 80000
WHERE employee_id = 1;
```

Important: always understand your `WHERE` condition before executing an update.

Without `WHERE`:

```
UPDATE employees
SET salary = 80000;
```

Every employee's salary becomes 80000.

**DELETE**

Removes records.

```
DELETE FROM employees
WHERE employee_id = 9;
```

Without `WHERE`, every row is deleted.

### **C. DQL — retrieving data**

```
SELECT name, salary
FROM employees;
```

Filter records:

```
SELECT *
FROM employees
WHERE salary > 60000;
```

Sort records:

```
SELECT *
FROM employees
ORDER BY salary DESC;
```

We'll understand filtering and sorting in detail shortly.

### **D. DCL — permissions**

Imagine an application has a database user called `report_user`.

You want that user to read employee information but not modify it.

```
GRANT SELECT ON employees TO report_user;
```

Remove that permission:

```
REVOKE SELECT ON employees FROM report_user;
```

This is useful in production systems because not every application user or database role should have full database access.

### **E. TCL — transaction control**

A transaction is a group of database operations treated as one logical unit.

For example, transferring ₹1,000 from account A to account B involves:

1. Subtracting ₹1,000 from A.
2. Adding ₹1,000 to B.

Both operations must succeed together.

```
BEGIN;

UPDATE accounts
SET balance = balance - 1000
WHERE account_id = 1;

UPDATE accounts
SET balance = balance + 1000
WHERE account_id = 2;

COMMIT;
```

`COMMIT` permanently commits the transaction under the configured durability guarantees.

If something goes wrong:

```
ROLLBACK;
```

This cancels the uncommitted changes.

You can also create a savepoint:

```
BEGIN;

UPDATE employees
SET salary = salary + 5000
WHERE employee_id = 1;

SAVEPOINT salary_updated;

UPDATE employees
SET salary = salary + 10000
WHERE employee_id = 2;

ROLLBACK TO SAVEPOINT salary_updated;

COMMIT;
```

The first update is retained; the second is undone.

We'll study transactions and concurrency much more deeply in Part 4.

## **1.1.2 SQL logical query evaluation order**

Very important for interviews

Consider this query:

```
SELECT department, AVG(salary) AS avg_salary
FROM employees
WHERE salary > 40000
GROUP BY department
HAVING AVG(salary) > 60000
ORDER BY avg_salary DESC
LIMIT 3;
```

A beginner often reads this from top to bottom and assumes PostgreSQL executes it in that exact order.

That is not how SQL's *logical* processing is described.

The conceptual order is:

## **Logical query processing order**

1. **FROM / JOIN**

   Identify the source tables and combine them.
2. **WHERE**

   Filter individual rows.
3. **GROUP BY**

   Group the remaining rows.
4. **HAVING**

   Filter groups.
5. **SELECT**

   Calculate and select output expressions.
6. **DISTINCT**

   Remove duplicate output rows.
7. **ORDER BY**

   Sort the output.
8. **LIMIT / OFFSET**

   Restrict the final result.

Let's understand each stage.

**Step 1 — FROM**

```
FROM employees
```

PostgreSQL identifies the source table.

**Step 2 — WHERE**

```
WHERE salary > 40000
```

Rows with salary greater than 40000 survive. Other rows are filtered out.

**Step 3 — GROUP BY**

```
GROUP BY department
```

Remaining employees are grouped by department.

**Step 4 — HAVING**

```
HAVING AVG(salary) > 60000
```

Groups whose average salary is not greater than 60000 are removed.

**Step 5 — SELECT**

```
SELECT department, AVG(salary) AS avg_salary
```

The output expressions are calculated.

**Step 6 — DISTINCT**

If specified, duplicate result rows are removed.

**Step 7 — ORDER BY**

```
ORDER BY avg_salary DESC
```

Sort by average salary from highest to lowest.

**Step 8 — LIMIT**

```
LIMIT 3
```

Return at most three rows.

### **Why does this order matter?**

It explains several common SQL errors.

### **Problem 1: Why can't WHERE use a SELECT alias?**

Consider:

```
SELECT salary * 12 AS annual_salary
FROM employees
WHERE annual_salary > 800000;
```

This is invalid in PostgreSQL.

Why?

Because `WHERE` is logically evaluated before `SELECT`.

At the point where `WHERE` runs, the alias `annual_salary` has not been defined in the logical processing model.

Correct query:

```
SELECT salary * 12 AS annual_salary
FROM employees
WHERE salary * 12 > 800000;
```

Another solution is to use a subquery:

```
SELECT *
FROM (
    SELECT
        name,
        salary * 12 AS annual_salary
    FROM employees
) AS employee_salaries
WHERE annual_salary > 800000;
```

Here the inner query produces a result containing `annual_salary`. The outer query can filter that result.

### **Problem 2: Why can't WHERE use aggregate functions?**

Invalid:

```
SELECT department, AVG(salary)
FROM employees
WHERE AVG(salary) > 60000
GROUP BY department;
```

Why?

`WHERE` filters individual rows, but `AVG()` calculates a value over a group.

The groups do not exist yet when `WHERE` is evaluated.

Use `HAVING`:

```
SELECT department, AVG(salary)
FROM employees
GROUP BY department
HAVING AVG(salary) > 60000;
```

Remember:

| WHERE                                 | HAVING                                  |
| ------------------------------------- | --------------------------------------- |
| Filters individual rows               | Filters groups                          |
| Evaluated before grouping             | Evaluated after grouping                |
| Normally used with row conditions     | Commonly used with aggregate conditions |
| Cannot directly use aggregate results | Can use aggregate results               |

### **Problem 3: Why can't WHERE use a window function?**

Invalid:

```
SELECT
    name,
    salary,
    RANK() OVER (ORDER BY salary DESC) AS salary_rank
FROM employees
WHERE salary_rank <= 3;
```

Window functions are logically evaluated after `WHERE`.

You can filter their results in an outer query:

```
SELECT *
FROM (
    SELECT
        name,
        salary,
        RANK() OVER (ORDER BY salary DESC) AS salary_rank
    FROM employees
) AS ranked_employees
WHERE salary_rank <= 3;
```

We'll learn window functions in Part 3.

### **Logical order vs physical execution plan**

This is an important distinction.

**Logical query processing order** is the conceptual order used to understand SQL semantics.

**Physical execution plan** is how PostgreSQL actually performs the query.

For example:

```
SELECT *
FROM employees
WHERE employee_id = 5;
```

PostgreSQL might use:

- An index scan.
- An index-only scan, if the query and visibility conditions allow it.
- A sequential scan.

The optimizer chooses a plan based on available indexes, table statistics, estimated costs and other factors.

It does not have to physically execute every operation in the logical order shown above.

You can inspect a plan using:

```
EXPLAIN
SELECT *
FROM employees
WHERE employee_id = 5;
```

To execute the query and collect actual runtime information:

```
EXPLAIN ANALYZE
SELECT *
FROM employees
WHERE employee_id = 5;
```

We'll study these plans properly in Part 5.

**Interview takeaway:** Logical evaluation order explains why a SQL query behaves as it does. The execution plan explains how PostgreSQL implements it.

# **Topic 1.2 — Filtering, conditions, data types, dates and strings**

This is where you'll start solving actual SQL interview problems.

## **1.2.1 Comparison operators**

Comparison operators compare values.

| Operator | Meaning                  |
| -------- | ------------------------ |
| `=`      | Equal to                 |
| `!=`     | Not equal to             |
| `<>`     | Not equal to             |
| `>`      | Greater than             |
| `<`      | Less than                |
| `>=`     | Greater than or equal to |
| `<=`     | Less than or equal to    |

Example: Find employees earning more than 60000.

```
SELECT *
FROM employees
WHERE salary > 60000;
```

Find employees whose age is exactly 25:

```
SELECT *
FROM employees
WHERE age = 25;
```

Find employees whose salary is not 50000:

```
SELECT *
FROM employees
WHERE salary <> 50000;
```

`!=` and `<>` both work in PostgreSQL. `<>` is the standard SQL not-equal operator.

## **1.2.2 Logical operators — AND, OR, NOT**

These combine conditions.

**AND:** All conditions must be true.

Find Engineering employees earning more than 60000:

```
SELECT *
FROM employees
WHERE department = 'Engineering'
  AND salary > 60000;
```

**OR:** At least one condition must be true.

Find employees in Engineering or HR:

```
SELECT *
FROM employees
WHERE department = 'Engineering'
   OR department = 'HR';
```

**NOT:** Negates a condition.

```
SELECT *
FROM employees
WHERE NOT department = 'Engineering';
```

Important: SQL evaluates `AND` before `OR` unless parentheses change the grouping.

For example:

```
WHERE department = 'Engineering'
   OR department = 'HR'
  AND salary > 60000
```

is interpreted as:

```
WHERE department = 'Engineering'
   OR (
       department = 'HR'
       AND salary > 60000
   )
```

If you want both departments to satisfy the salary condition:

```
WHERE (
    department = 'Engineering'
    OR department = 'HR'
)
AND salary > 60000;
```

**Interview habit:** Use parentheses whenever mixed `AND` and `OR` conditions could be ambiguous.

## **1.2.3 BETWEEN**

Find employees earning between 50000 and 80000:

```
SELECT *
FROM employees
WHERE salary BETWEEN 50000 AND 80000;
```

`BETWEEN` is inclusive of both endpoints.

It is equivalent to:

```
WHERE salary >= 50000
  AND salary <= 80000;
```

This matters especially for date and timestamp ranges.

For a timestamp column, this query can be dangerous:

```
WHERE created_at BETWEEN
    '2026-01-01 00:00:00'
    AND '2026-01-31 00:00:00';
```

It excludes almost the entire final day of January.

A better pattern for timestamp ranges is a half-open interval:

```
WHERE created_at >= TIMESTAMP '2026-01-01 00:00:00'
  AND created_at <  TIMESTAMP '2026-02-01 00:00:00';
```

This includes all of January and excludes February.

## **1.2.4 IN and NOT IN**

`IN` checks whether a value matches any value in a list.

```
SELECT *
FROM employees
WHERE department IN ('Engineering', 'HR');
```

Equivalent to:

```
WHERE department = 'Engineering'
   OR department = 'HR';
```

`NOT IN` excludes the listed values:

```
SELECT *
FROM employees
WHERE department NOT IN ('Engineering', 'HR');
```

It excludes employees in Engineering and HR.

But be careful: `NOT IN` has a major problem when its list or subquery contains `NULL`. We'll study that in Topic 1.3.

## **1.2.5 LIKE and ILIKE**

These operators are used for pattern matching.

SQL provides two important wildcard characters:

| Wildcard | Meaning                 |
| -------- | ----------------------- |
| `%`      | Zero or more characters |
| `_`      | Exactly one character   |

Find employees whose names begin with `A`:

```
SELECT *
FROM employees
WHERE name LIKE 'A%';
```

Find names ending with `a`:

```
SELECT *
FROM employees
WHERE name LIKE '%a';
```

Find names containing `ar`:

```
SELECT *
FROM employees
WHERE name LIKE '%ar%';
```

Find names with exactly five characters:

```
SELECT *
FROM employees
WHERE name LIKE '_____';
```

Five underscores mean five characters.

### **LIKE vs ILIKE**

PostgreSQL supports both:

- `LIKE`: case-sensitive pattern matching.
- `ILIKE`: case-insensitive pattern matching.

```
SELECT *
FROM employees
WHERE name LIKE 'r%';
```

This matches lowercase `r` at the beginning.

```
SELECT *
FROM employees
WHERE name ILIKE 'r%';
```

This matches both lowercase `r` and uppercase `R`.

**Important:** `ILIKE` is PostgreSQL-specific, not portable standard SQL syntax.

## **1.2.6 CASE WHEN — conditional logic in SQL**

This is one of the most useful SQL features.

Think of `CASE WHEN` as an if-else structure.

Java:

```
if (salary >= 80000) {
    category = "High";
} else if (salary >= 50000) {
    category = "Medium";
} else {
    category = "Low";
}
```

SQL:

```
SELECT
    name,
    salary,
    CASE
        WHEN salary >= 80000 THEN 'High'
        WHEN salary >= 50000 THEN 'Medium'
        ELSE 'Low'
    END AS salary_category
FROM employees;
```

Possible output:

| name    | salary | salary_category |
| ------- | ------ | --------------- |
| Ravi    | 70000  | Medium          |
| Priya   | 50000  | Medium          |
| Karthik | 90000  | High            |
| Rahul   | 45000  | Low             |

Notice that SQL checks conditions in order. Once a condition matches, that branch is selected.

### **Example: Score classification**

Suppose an online platform classifies users based on their scores.

```
SELECT
    name,
    salary,
    CASE
        WHEN salary < 50000 THEN 'Below 50K'
        WHEN salary < 75000 THEN '50K-75K'
        WHEN salary < 100000 THEN '75K-100K'
        ELSE '100K+'
    END AS salary_range
FROM employees;
```

You don't need to repeat the lower bound in every condition because previous conditions have already been excluded.

### **Example: Conditional status**

```
SELECT
    name,
    CASE
        WHEN email IS NULL THEN 'Email Missing'
        ELSE 'Email Available'
    END AS email_status
FROM employees;
```

We'll revisit conditional aggregation in Part 2.

## **1.2.7 COALESCE() and NULLIF()**

These functions are particularly useful when dealing with missing values and calculations.

### **COALESCE()**

Returns the first non-NULL value.

```
SELECT
    name,
    COALESCE(email, 'Not Provided') AS email
FROM employees;
```

For Karthik, the email is `NULL`, so PostgreSQL returns `Not Provided`.

For Ravi, it returns `ravi@gmail.com`.

Multiple arguments are allowed:

```
SELECT COALESCE(NULL, NULL, 'Hello', 'World');
```

Output:

```
Hello
```

Typical uses:

- Displaying default values.
- Avoiding NULL in calculations.
- Providing fallback values.

### **NULLIF()**

Returns `NULL` if two expressions are equal; otherwise returns the first expression.

```
SELECT NULLIF(10, 10);
```

Output: `NULL`.

```
SELECT NULLIF(10, 5);
```

Output: `10`.

Why is this useful?

Suppose you calculate a conversion rate:

\\[ \text{Conversion Rate} = \frac{\text{Successful Transactions}}{\text{Total Transactions}} \times 100 \\]

What happens if the total transaction count is zero?

You get a division-by-zero error.

Use:

```
SELECT
    successful_transactions * 100.0
    / NULLIF(total_transactions, 0)
    AS conversion_rate;
```

If `total_transactions = 0`, the denominator becomes `NULL`. The result is `NULL`, not a division-by-zero error.

If you want zero instead of NULL:

```
SELECT COALESCE(
    successful_transactions * 100.0
    / NULLIF(total_transactions, 0),
    0
) AS conversion_rate;
```

This combination is extremely useful in real-world analytics.

## **1.2.8 String functions**

PostgreSQL provides several functions for manipulating strings.

Let's understand the most important ones.

| Function      | Purpose                   | Example                                   |
| ------------- | ------------------------- | ----------------------------------------- |
| `LOWER()`     | Convert to lowercase      | `LOWER('HELLO')` → `hello`                |
| `UPPER()`     | Convert to uppercase      | `UPPER('hello')` → `HELLO`                |
| `LENGTH()`    | Count characters          | `LENGTH('Hello')` → `5`                   |
| `TRIM()`      | Remove surrounding spaces | `TRIM(' Hi ')` → `Hi`                     |
| `SUBSTRING()` | Extract part of a string  | `SUBSTRING('Karthik', 1, 4)` → `Kart`     |
| `CONCAT()`    | Join strings              | `CONCAT('Hello', 'World')` → `HelloWorld` |

### **LOWER and UPPER**

```
SELECT
    LOWER(name),
    UPPER(name)
FROM employees;
```

### **LENGTH**

```
SELECT
    name,
    LENGTH(name) AS name_length
FROM employees;
```

### **TRIM**

```
SELECT TRIM('   Karthik   ');
```

Output:

```
Karthik
```

There are also:

- `LTRIM()` — remove leading characters/spaces.
- `RTRIM()` — remove trailing characters/spaces.

### **SUBSTRING**

```
SELECT SUBSTRING('Karthik', 1, 4);
```

Output:

```
Kart
```

PostgreSQL string positions start at 1.

### **CONCAT**

```
SELECT CONCAT('Hello', ' ', 'World');
```

Output:

```
Hello World
```

PostgreSQL also supports the `||` concatenation operator:

```
SELECT 'Hello' || ' ' || 'World';
```

A useful detail: `CONCAT()` treats NULL arguments as empty strings, while `||` normally produces NULL if either operand is NULL.

## **1.2.9 Numeric functions**

These are frequently used in interview queries and reports.

| Function  | Meaning        | Example            | Result |
| --------- | -------------- | ------------------ | ------ |
| `ROUND()` | Round a number | `ROUND(12.567, 2)` | 12.57  |
| `FLOOR()` | Round down     | `FLOOR(12.9)`      | 12     |
| `CEIL()`  | Round up       | `CEIL(12.1)`       | 13     |
| `ABS()`   | Absolute value | `ABS(-20)`         | 20     |

Examples:

```
SELECT ROUND(123.456, 2);
```

Result: `123.46`.

```
SELECT FLOOR(12.99);
```

Result: `12`.

```
SELECT CEIL(12.01);
```

Result: `13`.

```
SELECT ABS(-100);
```

Result: `100`.

These functions are useful for:

- Financial calculations.
- Percentages.
- Score ranges.
- Price calculations.
- Statistical reports.

## **1.2.10 Type conversion — CAST and ::**

Sometimes values need to be converted from one data type to another.

For example, a string containing a number:

```
SELECT CAST('100' AS INTEGER);
```

Output:

```
100
```

PostgreSQL also provides a shorter syntax:

```
SELECT '100'::INTEGER;
```

Both do the same conversion.

More examples:

```
SELECT CAST('2026-12-13' AS DATE);
```

```
SELECT '2026-12-13'::DATE;
```

Convert an integer into a decimal:

```
SELECT CAST(10 AS NUMERIC) / 3;
```

Output is approximately:

```
3.3333333333333333
```

### **Why is type conversion important?**

Suppose a table stores age as text:

```
'20'
'25'
'100'
```

A text comparison can behave differently from a numeric comparison.

```
SELECT *
FROM some_table
WHERE age_text > '25';
```

This is a text comparison, not a numerical comparison.

If the values are valid numeric strings, you can convert them:

```
SELECT *
FROM some_table
WHERE age_text::INTEGER > 25;
```

In real systems, choose the correct column type at schema design time instead of repeatedly converting badly typed data.

## **1.2.11 Integer division vs decimal division**

Important interview topic

This is a common source of incorrect percentage calculations.

Consider:

```
SELECT 5 / 2;
```

PostgreSQL returns:

```
2
```

Why?

Both operands are integers, so PostgreSQL performs integer division and discards the fractional part.

Now:

```
SELECT 5.0 / 2;
```

Output:

```
2.5000000000000000
```

The decimal operand causes a non-integer division.

### **Real interview example: Transaction success rate**

Suppose you have:

| transaction_id | status  |
| -------------- | ------- |
| 1              | SUCCESS |
| 2              | SUCCESS |
| 3              | FAILED  |
| 4              | SUCCESS |
| 5              | FAILED  |

There are:

- 3 successful transactions.
- 5 total transactions.

Success rate:

\\[ \frac{3}{5} \times 100 = 60\\% \\]

In SQL, a simplified calculation:

```
SELECT
    3 * 100.0 / 5 AS success_percentage;
```

Output:

```
60.0000000000000000
```

Notice `100.0`, not `100`.

A reusable calculation pattern is:

```
SELECT
    successful_count * 100.0
    / NULLIF(total_count, 0)
    AS success_percentage;
```

### **Common mistake**

```
SELECT 3 / 5 * 100;
```

The division happens first:

```
3 / 5 = 0
0 * 100 = 0
```

Incorrect answer: `0`.

Correct:

```
SELECT 3 * 100.0 / 5;
```

Or:

```
SELECT 3::NUMERIC / 5 * 100;
```

**Rule:** When calculating ratios or percentages, make sure the division is performed using a numeric/decimal type.

## **1.2.12 Dates and timestamps**

Dates are essential in backend applications.

Examples:

- Employee joining date.
- User registration date.
- Payment creation time.
- Order delivery time.
- Login and logout times.

PostgreSQL has several date/time types.

| Type          | Stores                                                                        |
| ------------- | ----------------------------------------------------------------------------- |
| `DATE`        | Calendar date                                                                 |
| `TIME`        | Time of day                                                                   |
| `TIMESTAMP`   | Date and time without time-zone semantics                                     |
| `TIMESTAMPTZ` | Timestamp representing an instant, with time-zone-aware input/output behavior |
| `INTERVAL`    | Duration or time interval                                                     |

### **DATE**

```
SELECT DATE '2026-12-13';
```

### **TIMESTAMP**

```
SELECT TIMESTAMP '2026-12-13 10:30:00';
```

### **TIMESTAMPTZ**

```
SELECT TIMESTAMPTZ '2026-12-13 10:30:00+05:30';
```

`TIMESTAMPTZ` stores an instant internally, normalized to UTC. It does not preserve the original named time zone or original offset as entered. PostgreSQL displays it according to the current session time zone.

### **Date comparisons**

Find employees who joined after January 1, 2023:

```
SELECT *
FROM employees
WHERE joining_date > DATE '2023-01-01';
```

Find employees who joined in 2023 or later:

```
SELECT *
FROM employees
WHERE joining_date >= DATE '2023-01-01';
```

Find employees who joined before 2022:

```
SELECT *
FROM employees
WHERE joining_date < DATE '2022-01-01';
```

### **Find records in a particular month**

Suppose we want all employees who joined in January 2023.

One way:

```
SELECT *
FROM employees
WHERE joining_date >= DATE '2023-01-01'
  AND joining_date < DATE '2023-02-01';
```

This range-based pattern is very useful.

For a timestamp column, it is also safer than trying to match a timestamp to one exact date value.

## **1.2.13 EXTRACT()**

`EXTRACT()` retrieves a particular component of a date or timestamp.

Syntax:

```
EXTRACT(field FROM source)
```

Example:

```
SELECT
    name,
    EXTRACT(YEAR FROM joining_date) AS joining_year
FROM employees;
```

Other examples:

```
SELECT EXTRACT(MONTH FROM DATE '2026-12-13');
```

Result: `12`.

```
SELECT EXTRACT(DAY FROM DATE '2026-12-13');
```

Result: `13`.

You can extract:

- `YEAR`
- `MONTH`
- `DAY`
- `HOUR`
- `MINUTE`
- `SECOND`
- `DOW` — day of week, Sunday = 0.
- `ISODOW` — ISO day of week, Monday = 1 and Sunday = 7.
- `QUARTER`
- `WEEK`

### **Example: Find employees who joined in 2023**

```
SELECT *
FROM employees
WHERE EXTRACT(YEAR FROM joining_date) = 2023;
```

This is easy to read, but there is a performance consideration: applying a function to a column may make a normal index less useful for this condition.

A more index-friendly range is often:

```
SELECT *
FROM employees
WHERE joining_date >= DATE '2023-01-01'
  AND joining_date < DATE '2024-01-01';
```

We'll explore why in Part 5.

## **1.2.14 DATE_TRUNC()**

`DATE_TRUNC()` truncates a date/time value to a chosen precision.

Syntax:

```
DATE_TRUNC('precision', timestamp)
```

Examples:

```
SELECT DATE_TRUNC(
    'month',
    TIMESTAMP '2026-12-13 14:35:50'
);
```

Result:

```
2026-12-01 00:00:00
```

Another:

```
SELECT DATE_TRUNC(
    'year',
    TIMESTAMP '2026-12-13 14:35:50'
);
```

Result:

```
2026-01-01 00:00:00
```

Common precisions:

- `year`
- `quarter`
- `month`
- `week`
- `day`
- `hour`
- `minute`
- `second`

### **Practical example: Monthly grouping key**

```
SELECT
    DATE_TRUNC('month', TIMESTAMP '2026-12-13 14:35:50')
    AS month_start;
```

This is useful in analytics queries that group records by month. We'll use it more extensively in Part 2.

## **1.2.15 MAKE_DATE()**

`MAKE_DATE()` creates a date using year, month and day.

Syntax:

```
MAKE_DATE(year, month, day)
```

Example:

```
SELECT MAKE_DATE(2026, 12, 13);
```

Output:

```
2026-12-13
```

Why is this useful?

Suppose a table contains separate columns:

| year | month | day |
| ---- | ----- | --- |
| 2026 | 12    | 13  |
| 2025 | 6     | 20  |

You can construct actual dates:

```
SELECT
    MAKE_DATE(year, month, day) AS full_date
FROM calendar_parts;
```

It is also useful when solving questions that provide year/month/day components separately.

Invalid dates, such as month 13, produce an error.

## **1.2.16 TO_CHAR()**

`TO_CHAR()` converts date/time or numeric values into formatted text.

Syntax:

```
TO_CHAR(value, format)
```

Example:

```
SELECT TO_CHAR(
    DATE '2026-12-13',
    'DD-MM-YYYY'
);
```

Output:

```
13-12-2026
```

Other examples:

```
SELECT TO_CHAR(
    DATE '2026-12-13',
    'Month'
);
```

Returns the month name (with padding).

```
SELECT TO_CHAR(
    DATE '2026-12-13',
    'YYYY'
);
```

Returns:

```
2026
```

Formatting patterns worth knowing:

| Pattern | Meaning              |
| ------- | -------------------- |
| `YYYY`  | Four-digit year      |
| `YY`    | Two-digit year       |
| `MM`    | Month number         |
| `Month` | Full month name      |
| `Mon`   | Abbreviated month    |
| `DD`    | Day of month         |
| `HH24`  | Hour, 24-hour format |
| `MI`    | Minutes              |
| `SS`    | Seconds              |

Example:

```
SELECT TO_CHAR(
    TIMESTAMP '2026-12-13 17:45:30',
    'DD Mon YYYY HH24:MI:SS'
);
```

Output:

```
13 Dec 2026 17:45:30
```

**Important distinction:** `TO_CHAR()` returns text. Don't use it unnecessarily for date filtering, because converting dates to strings can make comparisons and indexing less effective.

## **1.2.17 Interval arithmetic**

An `INTERVAL` represents a duration or period of time.

Examples:

```
SELECT INTERVAL '2 days';
```

```
SELECT INTERVAL '3 hours';
```

```
SELECT INTERVAL '1 year 2 months';
```

### **Add days to a date**

```
SELECT DATE '2026-12-13' + INTERVAL '5 days';
```

Result:

```
2026-12-18 00:00:00
```

### **Subtract two dates**

```
SELECT DATE '2026-12-13' - DATE '2026-12-10';
```

Result:

```
3
```

When subtracting two `DATE` values, PostgreSQL returns the number of days as an integer.

### **Subtract timestamps**

```
SELECT
    TIMESTAMP '2026-12-13 17:00:00'
    -
    TIMESTAMP '2026-12-13 14:30:00';
```

Result:

```
02:30:00
```

This is an interval.

### **Real-world example: Order processing duration**

Imagine:

| order_id | created_at | delivered_at |
| -------- | ---------- | ------------ |
| 1        | 10:00      | 12:30        |
| 2        | 09:00      | 15:00        |

You want to calculate delivery duration:

```
SELECT
    order_id,
    delivered_at - created_at AS delivery_duration
FROM orders;
```

The result is an interval for each order.

## **1.2.18 EXTRACT(EPOCH FROM ...)**

Sometimes an interview asks for duration in seconds or minutes, not an interval.

`EXTRACT(EPOCH FROM interval)` converts an interval into seconds.

Example:

```
SELECT EXTRACT(
    EPOCH FROM INTERVAL '2 hours 30 minutes'
);
```

Result:

```
9000
```

Why?

\\[ 2 \times 3600 + 30 \times 60 = 9000 \\]

### **Convert to minutes**

```
SELECT EXTRACT(
    EPOCH FROM INTERVAL '2 hours 30 minutes'
) / 60;
```

Result: `150`.

### **Convert to hours**

```
SELECT EXTRACT(
    EPOCH FROM INTERVAL '2 hours 30 minutes'
) / 3600;
```

Result: `2.5`.

### **Real-world problem: Calculate time between two events**

```
SELECT
    order_id,
    EXTRACT(EPOCH FROM (delivered_at - created_at))
        AS duration_seconds
FROM orders;
```

This is useful in:

- Payment processing.
- API response time analysis.
- Login/logout duration.
- Order delivery time.
- User session duration.

## **1.2.19 AT TIME ZONE — UTC and IST normalization**

Important for real backend applications

Applications can serve users from different time zones.

For example:

- A server may store an event at a particular UTC instant.
- A user in India wants to see it in IST.
- A user in New York wants to see it in Eastern Time.

You need to understand how timestamps and time zones work.

### **First: UTC vs IST**

- UTC is the global reference time.
- IST is UTC + 05:30.

For example:

```
UTC:  2026-12-13 10:00:00
IST:  2026-12-13 15:30:00
```

Both represent the same instant.

### **PostgreSQL TIMESTAMP vs TIMESTAMPTZ**

`TIMESTAMP`:

- Stores a date and time without a time-zone interpretation.
- Does not automatically convert based on the session time zone.

`TIMESTAMPTZ`:

- Represents an instant.
- Converts input to its internal UTC representation.
- Displays values using the session's configured time zone.

For real event timestamps, `TIMESTAMPTZ` is usually the better choice.

### **Example: Store an instant**

```
SELECT TIMESTAMPTZ '2026-12-13 10:00:00+00';
```

If the session time zone is `Asia/Kolkata`, the displayed result will correspond to:

```
2026-12-13 15:30:00+05:30
```

### **Change the session time zone**

```
SET TIME ZONE 'Asia/Kolkata';
```

You can inspect it:

```
SHOW TIME ZONE;
```

### **AT TIME ZONE: The important distinction**

The behavior depends on the input type.

**Case 1:&#x20;**`TIMESTAMP WITHOUT TIME ZONE`

You are telling PostgreSQL which time zone the naive timestamp belongs to.

```
SELECT
    TIMESTAMP '2026-12-13 10:00:00'
    AT TIME ZONE 'Asia/Kolkata';
```

This returns a `TIMESTAMPTZ`: it interprets 10:00 as Indian local time and identifies the corresponding instant.

**Case 2:&#x20;**`TIMESTAMPTZ`

You are asking PostgreSQL to display the instant as a local clock time in a particular time zone.

```
SELECT
    TIMESTAMPTZ '2026-12-13 10:00:00+00'
    AT TIME ZONE 'Asia/Kolkata';
```

This returns a `TIMESTAMP WITHOUT TIME ZONE` representing:

```
2026-12-13 15:30:00
```

The difference is:

| Input type    | `AT TIME ZONE` does                                                                     |
| ------------- | --------------------------------------------------------------------------------------- |
| `TIMESTAMP`   | Interprets the clock time in the specified zone and returns `TIMESTAMPTZ`               |
| `TIMESTAMPTZ` | Converts the instant into the specified zone's local clock time and returns `TIMESTAMP` |

### **Backend best practice**

For event timestamps such as order creation, payment completion and user activity:

1. Store the actual instant using `TIMESTAMPTZ`.
2. Keep the original user's time zone separately if the application needs to remember it.
3. Convert to the user's local zone when displaying or calculating local calendar dates.

Don't simply add or subtract 5 hours and 30 minutes for every timezone conversion. Time zones have daylight-saving rules and other historical changes. Use named zones such as `Asia/Kolkata` and `America/New_York`.

## **1.2.20 DATE_PART() and JUSTIFY_HOURS()**

These are PostgreSQL functions for working with intervals and durations.

### **DATE_PART()**

`DATE_PART()` extracts a component from a date, timestamp or interval.

Syntax:

```
DATE_PART('field', source)
```

Example:

```
SELECT DATE_PART(
    'hour',
    INTERVAL '2 hours 30 minutes'
);
```

Result:

```
2
```

Another:

```
SELECT DATE_PART(
    'minute',
    INTERVAL '2 hours 30 minutes'
);
```

Result:

```
30
```

Important: `DATE_PART('hour', interval)` returns the hour component, not the entire duration converted into hours.

For the total duration in hours, use:

```
SELECT EXTRACT(
    EPOCH FROM INTERVAL '2 hours 30 minutes'
) / 3600;
```

### **JUSTIFY_HOURS()**

This normalizes intervals by converting groups of 24 hours into days.

```
SELECT JUSTIFY_HOURS(
    INTERVAL '50 hours'
);
```

Result:

```
2 days 02:00:00
```

Another example:

```
SELECT JUSTIFY_HOURS(
    INTERVAL '27 hours'
);
```

Result:

```
1 day 03:00:00
```

This is useful when you have an interval expressed as a large number of hours and want a more readable day/hour representation.

Don't confuse `JUSTIFY_HOURS()` with converting a duration into a decimal number of days. For that, use epoch seconds and divide by 86400.

## **1.2.21 Range bucketing with CASE WHEN**

This is an important analytical SQL pattern.

Suppose a platform assigns users scores from 0 to 1000.

You want to categorize scores:

| Score    | Category     |
| -------- | ------------ |
| 0–200    | Beginner     |
| 201–400  | Intermediate |
| 401–600  | Advanced     |
| 601–800  | Expert       |
| 801–1000 | Master       |

SQL:

```
SELECT
    user_id,
    score,
    CASE
        WHEN score BETWEEN 0 AND 200 THEN 'Beginner'
        WHEN score BETWEEN 201 AND 400 THEN 'Intermediate'
        WHEN score BETWEEN 401 AND 600 THEN 'Advanced'
        WHEN score BETWEEN 601 AND 800 THEN 'Expert'
        WHEN score BETWEEN 801 AND 1000 THEN 'Master'
        ELSE 'Invalid Score'
    END AS score_category
FROM users;
```

This is called **range bucketing**.

### **Why is this useful?**

Companies often need to group continuous values into categories.

Examples:

- User age groups.
- Customer spending categories.
- Credit score ranges.
- Employee salary bands.
- Product price ranges.
- User engagement scores.

### **A more compact approach**

If the ranges are equal-width and start at zero, you can calculate a bucket mathematically.

For example, a bucket number for each 200-point range:

```
SELECT
    user_id,
    score,
    FLOOR(score / 200.0) AS bucket_number
FROM users
WHERE score >= 0
  AND score < 1000;
```

This gives:

| Score | Bucket number |
| ----- | ------------- |
| 0     | 0             |
| 150   | 0             |
| 200   | 1             |
| 350   | 1             |
| 400   | 2             |
| 999   | 4             |

Notice the boundary behavior: 200 belongs to bucket 1 in this formula, whereas our earlier `CASE` example placed 200 in the 0–200 category.

This is why you must be careful with range boundaries.

# **Topic 1.3 — NULL values and three-valued logic**

Extremely important for SQL interviews

This is one of the most misunderstood concepts in SQL.

If you understand `NULL` properly, you'll avoid many subtle bugs in production queries.

## **1.3.1 What exactly is NULL?**

`NULL` represents a missing, unknown or unavailable value.

It is not the same as:

| Value  | Meaning                   |
| ------ | ------------------------- |
| `0`    | Numeric zero              |
| `''`   | Empty string              |
| `' '`  | String containing a space |
| `NULL` | Missing or unknown value  |

Consider our employee table:

| employee_id | name    | email             |
| ----------- | ------- | ----------------- |
| 1           | Ravi    | ravi\@gmail.com   |
| 2           | Priya   | priya\@gmail.com  |
| 3           | Karthik | NULL              |
| 4           | Ananya  | ananya\@gmail.com |
| 5           | Rahul   | NULL              |

Karthik's email is not known or provided.

We cannot assume that his email is an empty string. It is explicitly missing.

## **1.3.2 SQL's three-valued logic**

In normal programming, you're probably familiar with two Boolean values:

- `TRUE`
- `FALSE`

SQL has a third logical result:

\- `UNKNOWN`

Why?

Because when a value is missing, SQL often cannot determine whether a comparison is true or false.

For example:

```
SELECT NULL = NULL;
```

Result:

```
NULL
```

Conceptually, the comparison produces `UNKNOWN`.

Why doesn't it return `TRUE`?

Because two missing values do not necessarily represent the same known value.

Similarly:

```
SELECT NULL = 10;
```

Result: `NULL` (unknown).

```
SELECT NULL <> 10;
```

Result: `NULL` (unknown).

This is the fundamental rule:

**Comparisons involving NULL usually produce UNKNOWN, not TRUE or FALSE.**

### **Truth table**

Here is a simplified truth table for the most important logical operators.

| A       | B       | A AND B | A OR B  |
| ------- | ------- | ------- | ------- |
| TRUE    | TRUE    | TRUE    | TRUE    |
| TRUE    | FALSE   | FALSE   | TRUE    |
| TRUE    | UNKNOWN | UNKNOWN | TRUE    |
| FALSE   | FALSE   | FALSE   | FALSE   |
| FALSE   | UNKNOWN | FALSE   | UNKNOWN |
| UNKNOWN | UNKNOWN | UNKNOWN | UNKNOWN |

For `NOT`:

| A       | NOT A   |
| ------- | ------- |
| TRUE    | FALSE   |
| FALSE   | TRUE    |
| UNKNOWN | UNKNOWN |

Remember:

- `TRUE AND UNKNOWN` → UNKNOWN.
- `FALSE AND UNKNOWN` → FALSE.
- `TRUE OR UNKNOWN` → TRUE.
- `FALSE OR UNKNOWN` → UNKNOWN.

This becomes important when filtering rows.

## **1.3.3 Why column = NULL does not work**

Suppose you want employees who have not provided an email address.

A beginner might write:

```
SELECT *
FROM employees
WHERE email = NULL;
```

This is incorrect.

Why?

`email = NULL` evaluates to UNKNOWN for every row, including rows where email is NULL.

The `WHERE` clause retains only rows for which its condition is TRUE. Both FALSE and UNKNOWN are filtered out.

Therefore, this query returns zero rows.

### **Correct: IS NULL**

```
SELECT *
FROM employees
WHERE email IS NULL;
```

Result:

| employee_id | name    | email |
| ----------- | ------- | ----- |
| 3           | Karthik | NULL  |
| 5           | Rahul   | NULL  |

To find employees who have provided an email:

```
SELECT *
FROM employees
WHERE email IS NOT NULL;
```

**Rule: Always use&#x20;**`IS NULL`**&#x20;and&#x20;**`IS NOT NULL`**&#x20;to test for NULL.**

## **1.3.4 IS DISTINCT FROM — NULL-safe comparison**

PostgreSQL provides a useful operator called `IS DISTINCT FROM`.

It compares two values while treating NULL as a comparable state.

```
SELECT NULL IS DISTINCT FROM NULL;
```

Result:

```
FALSE
```

Because both values are NULL, they are considered not distinct.

```
SELECT NULL IS DISTINCT FROM 10;
```

Result:

```
TRUE
```

Because one is NULL and the other is 10.

```
SELECT 10 IS DISTINCT FROM 10;
```

Result:

```
FALSE
```

### **IS NOT DISTINCT FROM**

This is the reverse operation.

```
SELECT NULL IS NOT DISTINCT FROM NULL;
```

Result:

```
TRUE
```

You can think of it as a NULL-safe equality comparison.

| Expression                       | Result  |
| -------------------------------- | ------- |
| `NULL = NULL`                    | UNKNOWN |
| `NULL IS DISTINCT FROM NULL`     | FALSE   |
| `NULL IS NOT DISTINCT FROM NULL` | TRUE    |
| `NULL IS DISTINCT FROM 10`       | TRUE    |
| `10 IS NOT DISTINCT FROM 10`     | TRUE    |

### **PostgreSQL vs MySQL**

MySQL has a NULL-safe equality operator:

```
a <=> b
```

PostgreSQL uses:

```
a IS NOT DISTINCT FROM b
```

And for NULL-safe inequality:

```
a IS DISTINCT FROM b
```

This difference is useful when moving SQL between database systems.

## **1.3.5 How aggregate functions handle NULL**

This is another frequent interview topic.

Consider the following table:

| employee_id | salary |
| ----------- | ------ |
| 1           | 50000  |
| 2           | 60000  |
| 3           | NULL   |
| 4           | 90000  |
| 5           | NULL   |

Let's run different aggregate functions.

### **COUNT(\*)**

```
SELECT COUNT(*)
FROM employees;
```

Counts all rows, including rows containing NULL values.

Result: `5`.

### **COUNT(column)**

```
SELECT COUNT(salary)
FROM employees;
```

Counts only non-NULL salary values.

Result: `3`.

### **SUM(column)**

```
SELECT SUM(salary)
FROM employees;
```

Result:

\\[ 50000 + 60000 + 90000 = 200000 \\]

NULL values are ignored.

### **AVG(column)**

```
SELECT AVG(salary)
FROM employees;
```

Result:

\\[ \frac{50000 + 60000 + 90000}{3} = 66666.67 \\]

Notice that the denominator is 3, not 5.

### **Comparison**

| Function        | NULL behavior          |
| --------------- | ---------------------- |
| `COUNT(*)`      | Counts every row       |
| `COUNT(column)` | Counts non-NULL values |
| `SUM(column)`   | Ignores NULL values    |
| `AVG(column)`   | Ignores NULL values    |
| `MIN(column)`   | Ignores NULL values    |
| `MAX(column)`   | Ignores NULL values    |

Important edge case:

If an aggregate such as `SUM()` or `AVG()` receives no non-NULL input values, it returns NULL. `COUNT()` returns zero.

For example:

```
SELECT SUM(salary)
FROM employees
WHERE employee_id = -1;
```

Result: `NULL`.

You can use:

```
SELECT COALESCE(SUM(salary), 0)
FROM employees
WHERE employee_id = -1;
```

Result: `0`.

## **1.3.6 How GROUP BY handles NULL**

Suppose we have these departments:

| employee_id | department  |
| ----------- | ----------- |
| 1           | Engineering |
| 2           | HR          |
| 3           | Engineering |
| 4           | NULL        |
| 5           | NULL        |

Run:

```
SELECT
    department,
    COUNT(*)
FROM employees
GROUP BY department;
```

PostgreSQL groups all NULL department values together.

Possible output:

| department  | count |
| ----------- | ----- |
| Engineering | 2     |
| HR          | 1     |
| NULL        | 2     |

This is worth remembering:

- In ordinary comparisons, `NULL = NULL` is UNKNOWN.
- In grouping, NULL values are placed in the same group.

There is no contradiction: grouping has its own rules for treating NULL values.

## **1.3.7 How UNIQUE constraints treat NULL in PostgreSQL**

Consider:

```
CREATE TABLE users (
    user_id INT PRIMARY KEY,
    email VARCHAR(100) UNIQUE
);
```

The `UNIQUE` constraint prevents duplicate non-NULL email values.

But by default, PostgreSQL treats NULL values as distinct for uniqueness.

Therefore, multiple rows can have NULL emails.

For example:

```
INSERT INTO users VALUES
(1, 'a@gmail.com'),
(2, NULL),
(3, NULL);
```

This is allowed by default.

However, duplicate non-NULL values are rejected:

```
INSERT INTO users VALUES
(4, 'a@gmail.com');
```

This fails because the email already exists.

### **PostgreSQL's NULLS NOT DISTINCT**

PostgreSQL also supports:

```
CREATE TABLE users_v2 (
    user_id INT PRIMARY KEY,
    email VARCHAR(100) UNIQUE NULLS NOT DISTINCT
);
```

Now multiple NULL values are treated as duplicates for this unique constraint. Only one NULL is permitted.

This is useful when a business rule requires at most one missing value.

**Interview takeaway:** A normal PostgreSQL `UNIQUE` constraint allows multiple NULL values by default. `NULLS NOT DISTINCT` changes that behavior.

## **1.3.8 The NOT IN + NULL trap**

Common interview trap

This is one of the most important SQL problems in this part.

Imagine two tables.

**users**

| user_id | name    |
| ------- | ------- |
| 1       | Ravi    |
| 2       | Priya   |
| 3       | Karthik |
| 4       | Ananya  |

**blocked_users**

| user_id |
| ------- |
| 2       |
| 3       |
| NULL    |

You want to find users who are not blocked.

A beginner might write:

```
SELECT *
FROM users
WHERE user_id NOT IN (
    SELECT user_id
    FROM blocked_users
);
```

What do you expect?

You might expect:

- Ravi
- Ananya

But the query returns no rows.

Why?

The subquery returns:

```
2, 3, NULL
```

Conceptually, `NOT IN` behaves like:

```
user_id <> 2
AND user_id <> 3
AND user_id <> NULL
```

For Ravi (`user_id = 1`):

```
1 <> 2       → TRUE
1 <> 3       → TRUE
1 <> NULL    → UNKNOWN
```

Combine them:

```
TRUE AND TRUE AND UNKNOWN = UNKNOWN
```

`WHERE` does not retain UNKNOWN.

The same issue happens for Ananya.

Therefore, no rows are returned.

### **Solution 1: Filter NULL in the subquery**

```
SELECT *
FROM users
WHERE user_id NOT IN (
    SELECT user_id
    FROM blocked_users
    WHERE user_id IS NOT NULL
);
```

Now the subquery returns only:

```
2, 3
```

The query correctly returns Ravi and Ananya.

### **Solution 2: Use NOT EXISTS**

This is often the safer and clearer approach.

```
SELECT *
FROM users u
WHERE NOT EXISTS (
    SELECT 1
    FROM blocked_users b
    WHERE b.user_id = u.user_id
);
```

How does it work?

For each user:

1. PostgreSQL checks whether a matching row exists in `blocked_users`.
2. If a matching row exists, `EXISTS` is TRUE.
3. If no matching row exists, `EXISTS` is FALSE.
4. `NOT EXISTS` reverses that result.

The NULL inside `blocked_users` does not create the same problem because the equality comparison with NULL is UNKNOWN, not a match.

Result:

| user_id | name   |
| ------- | ------ |
| 1       | Ravi   |
| 4       | Ananya |

### **NOT IN vs NOT EXISTS**

| NOT IN                                       | NOT EXISTS                                    |
| -------------------------------------------- | --------------------------------------------- |
| Compares a value against a list              | Checks whether a matching row exists          |
| Can be affected by NULL in the list/subquery | Does not have the same NULL poisoning problem |
| Needs care when the subquery can return NULL | Often safer for anti-join logic               |
| Useful for known non-NULL lists              | Often preferred for finding unmatched records |

**My recommendation:** When solving "find users/customers/orders with no matching record" questions, learn to recognize the `NOT EXISTS` pattern.

One qualification: `NOT EXISTS` is not automatically faster in every situation. PostgreSQL's optimizer can transform both forms. Correctness and NULL behavior come first; performance should be checked with an execution plan.

# **Part 2 of the foundation: Problem-solving questions**

Now let's connect the concepts to the eight questions in your syllabus.

I'll provide the problem, reasoning and solution. Try running each query yourself.

## **Problem 1 — Find employees whose salary is between two values**

**Question:** Find employees whose salary is between ₹50,000 and ₹80,000, inclusive.

Reasoning:

- We need employee rows.
- We need to filter by salary.
- Both boundary values should be included.

```
SELECT
    employee_id,
    name,
    salary
FROM employees
WHERE salary BETWEEN 50000 AND 80000;
```

Equivalent:

```
SELECT
    employee_id,
    name,
    salary
FROM employees
WHERE salary >= 50000
  AND salary <= 80000;
```

Concepts: `SELECT`, `WHERE`, `BETWEEN`, comparison operators.

## **Problem 2 — Find users who have not provided an email address**

**Question:** Find employees whose email is missing.

```
SELECT
    employee_id,
    name,
    email
FROM employees
WHERE email IS NULL;
```

Don't write `email = NULL`.

Concepts: `IS NULL`.

## **Problem 3 — Calculate the percentage of successful transactions**

Suppose you have:

```
CREATE TABLE transactions (
    transaction_id INT PRIMARY KEY,
    user_id INT,
    amount NUMERIC(10, 2),
    status VARCHAR(20)
);
```

Insert sample data:

```
INSERT INTO transactions VALUES
(1, 101, 1000, 'SUCCESS'),
(2, 102, 2000, 'FAILED'),
(3, 103, 1500, 'SUCCESS'),
(4, 104, 3000, 'SUCCESS'),
(5, 105, 500, 'FAILED');
```

There are 3 successful transactions out of 5.

A solution using conditional counting:

```
SELECT
    COUNT(*) FILTER (WHERE status = 'SUCCESS') * 100.0
    / NULLIF(COUNT(*), 0) AS success_percentage
FROM transactions;
```

Result:

```
60.00
```

`FILTER` is a PostgreSQL feature for filtering the input to an aggregate. We'll study conditional aggregation more deeply in Part 2.

Another way, using `CASE`:

```
SELECT
    SUM(
        CASE
            WHEN status = 'SUCCESS' THEN 1
            ELSE 0
        END
    ) * 100.0 / NULLIF(COUNT(*), 0) AS success_percentage
FROM transactions;
```

Concepts: `COUNT`, `SUM`, `CASE`, decimal division, `NULLIF`.

## **Problem 4 — Categorize users into age ranges**

**Question:** Classify users as:

- Under 18
- 18–25
- 26–40
- Above 40

Assume you have an `age` column.

```
SELECT
    name,
    age,
    CASE
        WHEN age < 18 THEN 'Under 18'
        WHEN age BETWEEN 18 AND 25 THEN '18-25'
        WHEN age BETWEEN 26 AND 40 THEN '26-40'
        WHEN age > 40 THEN 'Above 40'
        ELSE 'Unknown'
    END AS age_category
FROM employees;
```

Why include `ELSE 'Unknown'`?

It handles NULL ages and any other value not covered by the conditions.

Concepts: `CASE WHEN`, `BETWEEN`, NULL handling.

## **Problem 5 — Find records created in a particular month**

**Question:** Find all orders created in January 2026.

Assume `created_at` is a timestamp.

```
SELECT *
FROM orders
WHERE created_at >= TIMESTAMP '2026-01-01 00:00:00'
  AND created_at <  TIMESTAMP '2026-02-01 00:00:00';
```

Why not use:

```
WHERE EXTRACT(MONTH FROM created_at) = 1;
```

Because that finds January from every year, not just January 2026.

You would also need the year condition.

The range-based solution is clearer and often more index-friendly.

Concepts: timestamps, comparisons, date ranges.

## **Problem 6 — Find the duration between two events**

**Question:** Calculate the time between an order's creation and delivery in minutes.

```
SELECT
    order_id,
    EXTRACT(
        EPOCH FROM (delivered_at - created_at)
    ) / 60 AS duration_minutes
FROM orders;
```

Why divide by 60?

`EXTRACT(EPOCH FROM interval)` returns seconds.

\\[ \text{Minutes} = \frac{\text{Seconds}}{60} \\]

Concepts: timestamp subtraction, intervals, epoch.

## **Problem 7 — Find users who have no matching record in another table**

**Question:** Find users who have not made any orders.

Assume:

```
users(user_id, name)
orders(order_id, user_id, amount)
```

Use `NOT EXISTS`:

```
SELECT
    u.user_id,
    u.name
FROM users u
WHERE NOT EXISTS (
    SELECT 1
    FROM orders o
    WHERE o.user_id = u.user_id
);
```

Reasoning:

- Start with each user.
- Search for an order belonging to that user.
- If no matching order exists, return the user.

Concepts: subqueries, `NOT EXISTS`, NULL-safe anti-match logic.

We'll study joins and anti-joins in much greater detail in Part 2.

## **Problem 8 — Explain why NOT IN returns no rows when the subquery contains NULL**

**Question:**

```
SELECT *
FROM users
WHERE user_id NOT IN (
    SELECT user_id
    FROM blocked_users
);
```

Why might this return zero rows?

Because the subquery contains NULL, and the `NOT IN` comparison effectively includes a comparison against NULL.

That comparison evaluates to UNKNOWN. The combined condition can therefore become UNKNOWN, which is not accepted by `WHERE`.

Two fixes:

```
-- Fix 1
SELECT *
FROM users
WHERE user_id NOT IN (
    SELECT user_id
    FROM blocked_users
    WHERE user_id IS NOT NULL
);
```

Or:

```
-- Fix 2
SELECT *
FROM users u
WHERE NOT EXISTS (
    SELECT 1
    FROM blocked_users b
    WHERE b.user_id = u.user_id
);
```

# **Part 3: Common mistakes to remember**

These are worth keeping in your notes.

| Mistake                                               | Correct approach                                   |
| ----------------------------------------------------- | -------------------------------------------------- |
| `email = NULL`                                        | `email IS NULL`                                    |
| Using aggregate functions in `WHERE`                  | Use `HAVING`                                       |
| Using a `SELECT` alias in `WHERE`                     | Repeat the expression or use a subquery            |
| Using a window function directly in `WHERE`           | Use a subquery or CTE                              |
| `3 / 5 * 100`                                         | Use `3 * 100.0 / 5`                                |
| `NOT IN` with a nullable subquery                     | Filter NULL or use `NOT EXISTS`                    |
| Using `BETWEEN` carelessly with timestamps            | Prefer inclusive start, exclusive end              |
| Converting dates to text to filter them               | Use date/timestamp ranges                          |
| Treating NULL as zero                                 | Use `COALESCE()` when zero is the intended default |
| Assuming `TIMESTAMP` automatically handles time zones | Understand `TIMESTAMPTZ` and `AT TIME ZONE`        |

# **Part 4: Interview questions and answers**

These are common SQL interview-style questions, not claims that a particular company will ask these exact questions.

**Q1. What is the difference between SQL and PostgreSQL?**

SQL is a query language used to interact with relational databases. PostgreSQL is a relational database management system that implements SQL and provides additional features.

**Q2. What is the difference between DELETE, TRUNCATE and DROP?**

- DELETE removes selected rows or all rows.
- TRUNCATE removes all rows while preserving the table structure.
- DROP removes the table itself.

**Q3. What is the logical order of SQL query execution?**

`FROM/JOIN → WHERE → GROUP BY → HAVING → SELECT → DISTINCT → ORDER BY → LIMIT/OFFSET`.

**Q4. Why can't we use an aggregate function in WHERE?**

Because WHERE filters individual rows before grouping, whereas aggregate functions calculate values over groups. Use HAVING to filter groups.

**Q5. What is the difference between WHERE and HAVING?**

WHERE filters rows; HAVING filters groups after aggregation.

**Q6. What is the difference between LIKE and ILIKE?**

In PostgreSQL, LIKE is case-sensitive pattern matching, while ILIKE is case-insensitive pattern matching.

**Q7. What is the difference between COALESCE and NULLIF?**

- COALESCE returns the first non-NULL argument.
- NULLIF returns NULL if two expressions are equal; otherwise, it returns the first expression.

**Q8. What is the difference between COUNT(\*) and COUNT(column)?**

COUNT(\*) counts all rows. COUNT(column) counts only non-NULL values in that column.

**Q9. Why is integer division dangerous?**

Because it discards the fractional part when both operands are integers. This can produce incorrect percentages and ratios.

**Q10. What is the difference between TIMESTAMP and TIMESTAMPTZ?**

TIMESTAMP stores a date and time without time-zone semantics. TIMESTAMPTZ represents an instant and displays it according to the session time zone.

**Q11. What does EXTRACT(EPOCH FROM interval) return?**

It returns the interval's duration in seconds.

**Q12. Why can NOT IN behave unexpectedly when a subquery returns NULL?**

Because comparisons against NULL produce UNKNOWN, which can cause the WHERE condition to reject every candidate row.

**Q13. What is IS DISTINCT FROM?**

A NULL-safe comparison operator in PostgreSQL that treats NULL as a comparable state.

**Q14. What is the difference between logical query processing and physical execution?**

Logical processing describes the conceptual order of SQL operations. Physical execution is the actual plan chosen by PostgreSQL's optimizer.

# **Part 5: Your practice assignment**

Before moving to Part 2, I want you to solve these yourself. These are designed to check whether you can construct queries, not just recognize syntax.

Use the `employees` and `transactions` tables from this lesson.

**Part 1 practice checklist**

0/8 completed

**1. Find Engineering employees whose salary is greater than 60,000. Return name and salary.**

Filtering

**2. Find employees whose name starts with the letter 'A', case-insensitively.**

LIKE / ILIKE

**3. Display each employee's name and annual salary. Name the calculated column annual_salary.**

Expressions and aliases

**4. Classify salaries as Low (< 50,000), Medium (50,000–79,999), or High (80,000+).**

CASE WHEN

**5. Find employees who joined during 2023.**

Date filtering

**6. Display each employee's joining year and month.**

EXTRACT

**7. Calculate the success percentage of transactions. Ensure it works even if the table is empty.**

Aggregates and NULLIF

**8. Find users who have no orders. Explain why NOT EXISTS is safe if orders.user_id contains NULL.**

NOT EXISTS

## **Part 6: Final revision sheet**

These are the most important things to remember from Part 1.

| Topic                | Must remember                                                           |
| -------------------- | ----------------------------------------------------------------------- |
| SQL command families | DDL, DML, DQL, DCL, TCL                                                 |
| Query evaluation     | FROM → WHERE → GROUP BY → HAVING → SELECT → DISTINCT → ORDER BY → LIMIT |
| WHERE                | Filters individual rows                                                 |
| HAVING               | Filters groups                                                          |
| CASE                 | Conditional expressions                                                 |
| COALESCE             | First non-NULL value                                                    |
| NULLIF               | Returns NULL when two expressions are equal                             |
| Integer division     | Use decimal arithmetic for percentages                                  |
| LIKE                 | Case-sensitive pattern matching in PostgreSQL                           |
| ILIKE                | Case-insensitive pattern matching in PostgreSQL                         |
| EXTRACT              | Extract date/time components                                            |
| DATE_TRUNC           | Truncate to a date/time unit                                            |
| MAKE_DATE            | Construct a date from year, month and day                               |
| TO_CHAR              | Format a value as text                                                  |
| EPOCH                | Convert an interval into seconds                                        |
| AT TIME ZONE         | Interpret or convert timestamps depending on input type                 |
| IS NULL              | Test for missing values                                                 |
| COUNT(\*)            | Count all rows                                                          |
| COUNT(column)        | Count non-NULL values                                                   |
| NOT EXISTS           | Safe and useful for finding unmatched records                           |
| NOT IN               | Watch out for NULL values                                               |

## **What comes next — Part 2 of 6**

**Joins, aggregation, subqueries and CTEs.**

This is where SQL becomes much more interesting. We'll learn to solve problems involving multiple tables, grouping, department-wise statistics, customers with no orders, top values, correlated subqueries and complex business conditions.

You'll also start learning how to break down an unfamiliar SQL interview problem into smaller logical steps.

**My recommendation:** Don't rush through this part. Run the examples in PostgreSQL and attempt the eight practice questions. Once you are comfortable, tell me that Part 1 is complete, and we'll start Part 2.