# **SQL Preparation — Part 3 of 6**

## **Window Functions and Advanced SQL Problem Solving**



Critical for medium and hard SQL interviews

PostgreSQL



**Objective:** Learn to solve SQL problems involving ranking, transaction histories, time-series data, consecutive dates, user sessions, missing dates and analytical calculations.

In Part 1, you learned to filter data. In Part 2, you learned to combine tables and aggregate rows.

Now we'll learn something very powerful: **window functions**.

They allow you to calculate values across related rows while keeping the original rows in the result.

We'll cover every topic and all 13 problem-solving questions from your syllabus. I'll keep the explanations straightforward, with small examples first and more complex queries afterward.

# **0. Prepare our practice tables**

We'll use examples involving employees, transactions, user activity and payments.

You can create these tables in PostgreSQL.

```
CREATE TABLE employees (
    employee_id INT PRIMARY KEY,
    name VARCHAR(50),
    department VARCHAR(50),
    salary NUMERIC(10, 2)
);

INSERT INTO employees VALUES
(1, 'Ravi', 'Engineering', 90000),
(2, 'Priya', 'Engineering', 80000),
(3, 'Karthik', 'Engineering', 80000),
(4, 'Ananya', 'Engineering', 70000),
(5, 'Rahul', 'HR', 75000),
(6, 'Sneha', 'HR', 65000),
(7, 'Arjun', 'HR', 60000),
(8, 'Meera', 'Sales', 85000),
(9, 'John', 'Sales', 70000);
```

Transactions:

```
CREATE TABLE transactions (
    transaction_id INT PRIMARY KEY,
    user_id INT,
    amount NUMERIC(10, 2),
    transaction_time TIMESTAMPTZ
);

INSERT INTO transactions VALUES
(1, 101, 500, '2026-12-01 09:00:00+05:30'),
(2, 101, 700, '2026-12-01 10:00:00+05:30'),
(3, 101, 300, '2026-12-02 09:00:00+05:30'),
(4, 102, 1000, '2026-12-01 11:00:00+05:30'),
(5, 102, 200, '2026-12-03 12:00:00+05:30'),
(6, 103, 400, '2026-12-02 14:00:00+05:30');
```

User activity:

```
CREATE TABLE user_activity (
    user_id INT,
    activity_date DATE
);

INSERT INTO user_activity VALUES
(101, '2026-12-01'),
(101, '2026-12-02'),
(101, '2026-12-03'),
(101, '2026-12-05'),
(102, '2026-12-01'),
(102, '2026-12-03'),
(102, '2026-12-04'),
(103, '2026-12-01'),
(103, '2026-12-02'),
(103, '2026-12-03');
```

These datasets will help you understand the queries without needing a huge database.

# **Topic 3.1 — Window-function fundamentals and frame clauses**

## **3.1.1 What is a window function?**

Suppose you have this employee table:

| employee | department  | salary |
| -------- | ----------- | ------ |
| Ravi     | Engineering | 90000  |
| Priya    | Engineering | 80000  |
| Karthik  | Engineering | 80000  |
| Rahul    | HR          | 75000  |
| Sneha    | HR          | 65000  |

You want to calculate the average salary in each department.

One way is:

```
SELECT
    department,
    AVG(salary) AS average_salary
FROM employees
GROUP BY department;
```

Result:

| department  | average_salary |
| ----------- | -------------- |
| Engineering | 83333.33       |
| HR          | 70000          |

But there's a problem: the individual employee rows disappear.

What if you want both the employee's salary and the department's average salary?

This is where a window function helps.

```
SELECT
    name,
    department,
    salary,
    AVG(salary) OVER (
        PARTITION BY department
    ) AS department_average
FROM employees;
```

Result:

| name    | department  | salary | department_average |
| ------- | ----------- | ------ | ------------------ |
| Ravi    | Engineering | 90000  | 83333.33           |
| Priya   | Engineering | 80000  | 83333.33           |
| Karthik | Engineering | 80000  | 83333.33           |
| Rahul   | HR          | 75000  | 70000              |
| Sneha   | HR          | 65000  | 70000              |

Notice something important:

- `GROUP BY` combines multiple rows into fewer rows.
- A window function calculates across related rows but preserves the original rows.

**GROUP BY vs Window Function**

**GROUP BY**

# **2 rows**

One per department

Employee-level details are collapsed.

**Window function**

# **5 rows**

Original employees retained

Each employee also gets the department average.

This is the fundamental difference.

## **3.1.2 OVER()**

Every window function uses the `OVER()` clause.

Example:

```
SELECT
    name,
    salary,
    AVG(salary) OVER () AS company_average
FROM employees;
```

`OVER()` without anything inside means the entire result set is the window.

Every employee gets the same company-wide average.

Another example:

```
SELECT
    name,
    salary,
    SUM(salary) OVER () AS total_salary
FROM employees;
```

Every row gets the total salary of all employees.

## **3.1.3 PARTITION BY**

`PARTITION BY` divides rows into groups for window calculations.

Example:

```
SELECT
    name,
    department,
    salary,
    AVG(salary) OVER (
        PARTITION BY department
    ) AS department_avg
FROM employees;
```

It creates separate windows for:

- Engineering
- HR
- Sales

Each department gets its own average.

Think of `PARTITION BY` as grouping rows for a calculation, but without collapsing the rows.

## **3.1.4 ORDER BY inside OVER()**

You can order rows inside a window.

Example:

```
SELECT
    name,
    salary,
    ROW_NUMBER() OVER (
        ORDER BY salary DESC
    ) AS row_num
FROM employees;
```

The highest-paid employee gets row number 1.

Important: `ORDER BY` inside `OVER()` controls the order used by the window function. It does not guarantee the final output order.

For final display ordering, add an outer `ORDER BY`:

```
SELECT
    name,
    salary,
    ROW_NUMBER() OVER (
        ORDER BY salary DESC
    ) AS row_num
FROM employees
ORDER BY salary DESC;
```

## **3.1.5 Window frames**

This is slightly more advanced, but very important for running calculations.

A window frame specifies **which rows around the current row are included in the calculation**.

Imagine these sales:

| day | sales |
| --- | ----- |
| 1   | 100   |
| 2   | 200   |
| 3   | 300   |
| 4   | 400   |

You want a running total.

```
SELECT
    day,
    sales,
    SUM(sales) OVER (
        ORDER BY day
        ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
    ) AS running_total
FROM daily_sales;
```

Result:

| day | sales | running_total |
| --- | ----- | ------------- |
| 1   | 100   | 100           |
| 2   | 200   | 300           |
| 3   | 300   | 600           |
| 4   | 400   | 1000          |

Let's understand the frame.

- `UNBOUNDED PRECEDING`: Start from the first row in the window.
- `CURRENT ROW`: End at the current row.
- `UNBOUNDED FOLLOWING`: End at the last row in the window.

### **Common frame definitions**

| Frame                                                      | Meaning                            |
| ---------------------------------------------------------- | ---------------------------------- |
| `ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW`         | From first row through current row |
| `ROWS BETWEEN 2 PRECEDING AND CURRENT ROW`                 | Current row and previous two rows  |
| `ROWS BETWEEN CURRENT ROW AND 2 FOLLOWING`                 | Current row and next two rows      |
| `ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING` | Entire partition                   |

## **3.1.6 ROWS vs RANGE**

These are two different ways of defining a window frame.

**ROWS** counts physical rows in the ordered result.

```
ROWS BETWEEN 1 PRECEDING AND CURRENT ROW
```

Means the current row and the immediately previous row.

**RANGE** works with ordering values and their peers.

```
RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
```

Includes rows with ordering values up to the current value, including peers that have the same ordering value.

Consider:

| id | day | sales |
| -- | --- | ----- |
| 1  | 1   | 100   |
| 2  | 2   | 200   |
| 3  | 2   | 300   |
| 4  | 3   | 400   |

Query:

```
SELECT
    id,
    day,
    sales,
    SUM(sales) OVER (
        ORDER BY day
        RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
    ) AS range_total
FROM daily_sales;
```

Both rows with day 2 are peers, so they receive the same running total: 600.

With `ROWS`, the two day-2 rows are processed as separate row positions, and the running totals depend on their ordering within the peer group. To make that deterministic, add a unique tie-breaker:

```
SUM(sales) OVER (
    ORDER BY day, id
    ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
)
```

**Easy rule:**

- Use `ROWS` when you mean a fixed number of preceding/following rows.
- Use `RANGE` when you mean an ordering-value range and want peer values treated together.

## **3.1.7 Default frame behavior**

This is a common source of bugs.

When you write an aggregate window function with `ORDER BY` but no explicit frame, PostgreSQL's default frame is effectively:

```
RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
```

including the current row's peers.

That means this:

```
SUM(sales) OVER (ORDER BY day)
```

does not always behave like a row-by-row running total if multiple rows have the same day.

If you need a deterministic row-by-row running total, specify:

```
SUM(sales) OVER (
    ORDER BY day, id
    ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
)
```

This is a very useful habit.

## **3.1.8 Why LAST_VALUE() can surprise you**

Suppose we want the last salary in the department.

A beginner may write:

```
SELECT
    name,
    department,
    salary,
    LAST_VALUE(salary) OVER (
        PARTITION BY department
        ORDER BY salary
    ) AS last_salary
FROM employees;
```

But this may return the current row's salary rather than the last salary in the whole department.

Why?

Because the default frame ends at the current row and its peers.

To get the last value in the entire partition:

```
SELECT
    name,
    department,
    salary,
    LAST_VALUE(salary) OVER (
        PARTITION BY department
        ORDER BY salary
        ROWS BETWEEN UNBOUNDED PRECEDING
                 AND UNBOUNDED FOLLOWING
    ) AS last_salary
FROM employees;
```

Now the frame includes the entire department.

**Remember:** When using `LAST_VALUE()`, think carefully about the frame. If you mean the final value of the whole partition, explicitly extend the frame to `UNBOUNDED FOLLOWING`.

# **Topic 3.2 — Ranking, top-N per group and deduplication**

This is one of the most important parts of SQL interviews.

## **3.2.1 ROW_NUMBER()**

`ROW_NUMBER()` assigns a unique sequential number to every row in a window.

```
SELECT
    name,
    salary,
    ROW_NUMBER() OVER (
        ORDER BY salary DESC
    ) AS row_num
FROM employees;
```

Example output:

| name    | salary | row_num |
| ------- | ------ | ------- |
| Ravi    | 90000  | 1       |
| Meera   | 85000  | 2       |
| Priya   | 80000  | 3       |
| Karthik | 80000  | 4       |
| Rahul   | 75000  | 5       |

Notice Priya and Karthik have the same salary, but they get different row numbers.

If you want predictable ordering, add a tie-breaker:

```
ROW_NUMBER() OVER (
    ORDER BY salary DESC, employee_id
)
```

## **3.2.2 RANK()**

`RANK()` assigns the same rank to tied values, but skips subsequent rank numbers.

Example salaries:

```
90000
80000
80000
70000
```

Result:

| salary | rank |
| ------ | ---- |
| 90000  | 1    |
| 80000  | 2    |
| 80000  | 2    |
| 70000  | 4    |

There is no rank 3.

## **3.2.3 DENSE_RANK()**

`DENSE_RANK()` also gives the same rank to tied values, but it does not skip numbers.

| salary | dense_rank |
| ------ | ---------- |
| 90000  | 1          |
| 80000  | 2          |
| 80000  | 2          |
| 70000  | 3          |

### **The important comparison**

**Same salaries, three ranking functions**

| Salary | ROW_NUMBER | RANK | DENSE_RANK |
| ------ | ---------- | ---- | ---------- |
| 90000  | 1          | 1    | 1          |
| 80000  | 2          | 2    | 2          |
| 80000  | 3          | 2    | 2          |
| 70000  | 4          | 4    | 3          |

ROW_NUMBER assigns a unique number; RANK leaves gaps; DENSE_RANK does not.

When do you use each?

- `ROW_NUMBER()`: Select exactly one row per position.
- `RANK()`: Rank values while leaving gaps after ties.
- `DENSE_RANK()`: Rank distinct values without gaps.

## **3.2.4 NTILE()**

`NTILE(n)` divides rows into approximately equal-sized buckets.

Example:

```
SELECT
    name,
    salary,
    NTILE(4) OVER (
        ORDER BY salary DESC
    ) AS salary_quartile
FROM employees;
```

It divides employees into four groups, with row counts as evenly distributed as possible.

Uses:

- Divide customers into spending groups.
- Divide employees into salary bands.
- Segment users by activity.
- Create quartiles or deciles.

Important: `NTILE()` distributes rows, not necessarily distinct values. Tied values can be split across buckets.

## **3.2.5 Top N per group**

This is a very common interview pattern.

Question:

Find the top three highest-paid employees in each department.

You cannot simply use:

```
SELECT *
FROM employees
ORDER BY salary DESC
LIMIT 3;
```

That returns three employees overall, not three per department.

Use a window function:

```
WITH ranked_employees AS (
    SELECT
        employee_id,
        name,
        department,
        salary,
        ROW_NUMBER() OVER (
            PARTITION BY department
            ORDER BY salary DESC, employee_id
        ) AS rn
    FROM employees
)
SELECT *
FROM ranked_employees
WHERE rn <= 3;
```

How it works:

1. `PARTITION BY department` creates a separate ranking for each department.
2. `ORDER BY salary DESC` puts the highest salary first.
3. `ROW_NUMBER()` assigns a position.
4. The outer query keeps positions 1, 2 and 3.

### **What if ties should be retained?**

Use `RANK()` or `DENSE_RANK()` instead of `ROW_NUMBER()`.

For example, include everyone tied within the top three ranking positions:

```
WITH ranked_employees AS (
    SELECT
        employee_id,
        name,
        department,
        salary,
        RANK() OVER (
            PARTITION BY department
            ORDER BY salary DESC
        ) AS salary_rank
    FROM employees
)
SELECT *
FROM ranked_employees
WHERE salary_rank <= 3;
```

This may return more than three employees per department when there are ties.

## **3.2.6 Second-highest and Nth-highest salary**

Find the second-highest distinct salary:

```
WITH ranked AS (
    SELECT
        salary,
        DENSE_RANK() OVER (
            ORDER BY salary DESC
        ) AS rnk
    FROM employees
)
SELECT DISTINCT salary
FROM ranked
WHERE rnk = 2;
```

Why `DENSE_RANK()`?

Because we want the second-highest distinct salary.

If the salaries are:

```
90000
80000
80000
70000
```

Then:

- 90000 → rank 1
- 80000 → rank 2
- 70000 → rank 3

To find the Nth-highest distinct salary, replace `2` with N.

## **3.2.7 Latest record per user**

Suppose we want each user's latest transaction.

```
WITH ranked_transactions AS (
    SELECT
        transaction_id,
        user_id,
        amount,
        transaction_time,
        ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY transaction_time DESC, transaction_id DESC
        ) AS rn
    FROM transactions
)
SELECT
    transaction_id,
    user_id,
    amount,
    transaction_time
FROM ranked_transactions
WHERE rn = 1;
```

Why include `transaction_id DESC`?

Two transactions may have the same timestamp. A unique tie-breaker makes the result deterministic.

## **3.2.8 Third transaction for every user**

This is similar.

```
WITH ranked_transactions AS (
    SELECT
        transaction_id,
        user_id,
        amount,
        transaction_time,
        ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY transaction_time, transaction_id
        ) AS rn
    FROM transactions
)
SELECT *
FROM ranked_transactions
WHERE rn = 3;
```

This returns the third transaction by chronological order for each user.

Use `ROW_NUMBER()` when you mean the third transaction event, not the third distinct transaction amount.

## **3.2.9 Deduplication using ROW_NUMBER()**

Suppose a table has duplicate user records:

| user_id | email        | updated_at |
| ------- | ------------ | ---------- |
| 1       | a\@gmail.com | Dec 10     |
| 1       | a\@gmail.com | Dec 12     |
| 2       | b\@gmail.com | Dec 11     |
| 2       | b\@gmail.com | Dec 13     |

You want to retain only the latest record for each user.

```
WITH ranked AS (
    SELECT
        *,
        ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY updated_at DESC
        ) AS rn
    FROM user_records
)
SELECT *
FROM ranked
WHERE rn = 1;
```

This returns the latest record per user.

If you want to actually delete older duplicates, you need a stable unique row identifier and a carefully reviewed DELETE statement. Don't use a SELECT deduplication query as an automatic deletion command.

## **3.2.10 PostgreSQL DISTINCT ON**

PostgreSQL has a convenient feature called `DISTINCT ON`.

It can select the first row for each distinct key according to the specified ordering.

Example: Latest transaction per user.

```
SELECT DISTINCT ON (user_id)
    user_id,
    transaction_id,
    amount,
    transaction_time
FROM transactions
ORDER BY
    user_id,
    transaction_time DESC,
    transaction_id DESC;
```

This is shorter than the CTE + ROW_NUMBER solution.

Important rules:

- `DISTINCT ON (user_id)` chooses one row per user.
- The `ORDER BY` must begin with the DISTINCT ON expressions.
- The remaining ordering decides which row is retained.

`DISTINCT ON` is PostgreSQL-specific. It is not portable SQL syntax.

**Use ROW_NUMBER()** when you need ranking or want a more portable approach.

**Use DISTINCT ON** when you're writing PostgreSQL-specific SQL and simply need the first row per group.

# **Topic 3.3 — Offset and boundary window functions**

Ranking functions tell us the position of a row. Now we'll learn functions that help us compare one row with another.

These are particularly useful for event histories and time-series data.

## **3.3.1 LAG()**

`LAG()` retrieves a value from a previous row.

Example:

| day | sales |
| --- | ----- |
| 1   | 100   |
| 2   | 150   |
| 3   | 120   |
| 4   | 200   |

Query:

```
SELECT
    day,
    sales,
    LAG(sales) OVER (
        ORDER BY day
    ) AS previous_sales
FROM daily_sales;
```

Result:

| day | sales | previous_sales |
| --- | ----- | -------------- |
| 1   | 100   | NULL           |
| 2   | 150   | 100            |
| 3   | 120   | 150            |
| 4   | 200   | 120            |

The first row has no previous row, so its result is NULL.

### **LAG syntax**

```
LAG(column, offset, default_value) OVER (...)
```

For example:

```
LAG(sales, 2, 0) OVER (
    ORDER BY day
)
```

This retrieves the value two rows earlier. If there is no such row, it returns 0.

### **Calculate change from previous day**

```
SELECT
    day,
    sales,
    sales - LAG(sales) OVER (
        ORDER BY day
    ) AS sales_change
FROM daily_sales;
```

Result:

| day | sales | sales_change |
| --- | ----- | ------------ |
| 1   | 100   | NULL         |
| 2   | 150   | 50           |
| 3   | 120   | -30          |
| 4   | 200   | 80           |

This is useful for:

- Day-over-day revenue changes.
- Comparing consecutive stock prices.
- Detecting changes in account balances.
- Comparing a user's current and previous status.

## **3.3.2 LEAD()**

`LEAD()` is the opposite of LAG.

It retrieves a value from a future row.

```
SELECT
    day,
    sales,
    LEAD(sales) OVER (
        ORDER BY day
    ) AS next_sales
FROM daily_sales;
```

Result:

| day | sales | next_sales |
| --- | ----- | ---------- |
| 1   | 100   | 150        |
| 2   | 150   | 120        |
| 3   | 120   | 200        |
| 4   | 200   | NULL       |

Remember:

- `LAG()` → previous row.
- `LEAD()` → next row.

## **3.3.3 FIRST_VALUE()**

Returns the first value in the current window frame.

Example:

```
SELECT
    name,
    department,
    salary,
    FIRST_VALUE(name) OVER (
        PARTITION BY department
        ORDER BY salary DESC, employee_id
    ) AS highest_paid_employee
FROM employees;
```

Every employee in a department gets the name of that department's highest-paid employee.

## **3.3.4 LAST_VALUE()**

Returns the last value in the current window frame.

Remember the frame issue from Topic 3.1.

To get the lowest-paid employee's name in each department:

```
SELECT
    name,
    department,
    salary,
    LAST_VALUE(name) OVER (
        PARTITION BY department
        ORDER BY salary DESC, employee_id
        ROWS BETWEEN UNBOUNDED PRECEDING
                 AND UNBOUNDED FOLLOWING
    ) AS lowest_paid_employee
FROM employees;
```

Because we order by salary descending, the last row is the lowest-paid employee.

## **3.3.5 NTH_VALUE()**

Returns the value at a specified position within the current window frame.

Example:

```
SELECT
    name,
    department,
    salary,
    NTH_VALUE(name, 2) OVER (
        PARTITION BY department
        ORDER BY salary DESC, employee_id
        ROWS BETWEEN UNBOUNDED PRECEDING
                 AND UNBOUNDED FOLLOWING
    ) AS second_highest_employee
FROM employees;
```

This returns the second employee in each department's salary ordering.

Important: `NTH_VALUE()` is affected by the frame. If the frame doesn't yet contain the requested row, it may return NULL.

## **3.3.6 Detecting changes in user status**

Imagine an event history:

| user_id | event_time | status   |
| ------- | ---------- | -------- |
| 1       | 09:00      | ACTIVE   |
| 1       | 10:00      | ACTIVE   |
| 1       | 11:00      | INACTIVE |
| 1       | 12:00      | ACTIVE   |

We want to identify when the status changes.

```
SELECT
    user_id,
    event_time,
    status,
    LAG(status) OVER (
        PARTITION BY user_id
        ORDER BY event_time
    ) AS previous_status
FROM user_status_history;
```

To return only the rows where the status changed:

```
WITH status_changes AS (
    SELECT
        user_id,
        event_time,
        status,
        LAG(status) OVER (
            PARTITION BY user_id
            ORDER BY event_time
        ) AS previous_status
    FROM user_status_history
)
SELECT *
FROM status_changes
WHERE previous_status IS DISTINCT FROM status;
```

Why use `IS DISTINCT FROM`?

Because it compares values safely even when one of them is NULL. The first row, whose previous status is NULL, will also be treated as a change from the unknown previous state.

If you don't want the first row included, add:

```
AND previous_status IS NOT NULL
```

## **3.3.7 Detecting repeated identical events**

Suppose users make multiple payments. You want to identify consecutive payments with the same amount.

```
WITH payment_history AS (
    SELECT
        user_id,
        transaction_id,
        amount,
        transaction_time,
        LAG(amount) OVER (
            PARTITION BY user_id
            ORDER BY transaction_time, transaction_id
        ) AS previous_amount
    FROM transactions
)
SELECT *
FROM payment_history
WHERE amount = previous_amount;
```

This detects a payment whose amount equals the immediately preceding payment for the same user.

If you want to detect all repeated amounts, not just consecutive repetitions, that's a different problem and may require grouping or another window pattern.

# **Topic 3.4 — Advanced SQL interview patterns**

This is where several concepts work together.

We'll take each pattern separately.

## **3.4.1 Running totals and moving averages**

### **A. Running total**

A running total is a cumulative sum.

Example:

| day | sales |
| --- | ----- |
| 1   | 100   |
| 2   | 200   |
| 3   | 300   |
| 4   | 400   |

Expected result:

| day | sales | running_total |
| --- | ----- | ------------- |
| 1   | 100   | 100           |
| 2   | 200   | 300           |
| 3   | 300   | 600           |
| 4   | 400   | 1000          |

Query:

```
SELECT
    day,
    sales,
    SUM(sales) OVER (
        ORDER BY day
        ROWS BETWEEN UNBOUNDED PRECEDING
                 AND CURRENT ROW
    ) AS running_total
FROM daily_sales;
```

This is one of the most common window-function patterns.

### **B. Running total per user**

Suppose users make multiple transactions.

We want the cumulative transaction amount for each user.

```
SELECT
    user_id,
    transaction_id,
    amount,
    SUM(amount) OVER (
        PARTITION BY user_id
        ORDER BY transaction_time, transaction_id
        ROWS BETWEEN UNBOUNDED PRECEDING
                 AND CURRENT ROW
    ) AS cumulative_amount
FROM transactions;
```

Notice `PARTITION BY user_id`.

Each user gets an independent running total.

### **C. Cumulative account balance with debit and credit**

Suppose we have a ledger:

| transaction_id | user_id | transaction_type | amount |
| -------------- | ------- | ---------------- | ------ |
| 1              | 101     | CREDIT           | 1000   |
| 2              | 101     | DEBIT            | 200    |
| 3              | 101     | CREDIT           | 500    |
| 4              | 101     | DEBIT            | 100    |

To calculate the running balance, convert debits into negative values.

```
SELECT
    transaction_id,
    user_id,
    transaction_type,
    amount,
    SUM(
        CASE
            WHEN transaction_type = 'CREDIT' THEN amount
            WHEN transaction_type = 'DEBIT' THEN -amount
            ELSE 0
        END
    ) OVER (
        PARTITION BY user_id
        ORDER BY transaction_id
        ROWS BETWEEN UNBOUNDED PRECEDING
                 AND CURRENT ROW
    ) AS running_balance
FROM account_transactions;
```

Result:

| transaction_id | type   | amount | running_balance |
| -------------- | ------ | ------ | --------------- |
| 1              | CREDIT | 1000   | 1000            |
| 2              | DEBIT  | 200    | 800             |
| 3              | CREDIT | 500    | 1300            |
| 4              | DEBIT  | 100    | 1200            |

This pattern is useful in banking and payment systems.

### **D. Moving average**

A moving average calculates an average over a sliding window.

Suppose you want the average of the current day and previous two days.

```
SELECT
    day,
    sales,
    AVG(sales) OVER (
        ORDER BY day
        ROWS BETWEEN 2 PRECEDING
                 AND CURRENT ROW
    ) AS moving_average
FROM daily_sales;
```

Result:

| day | sales | moving_average |
| --- | ----- | -------------- |
| 1   | 100   | 100            |
| 2   | 200   | 150            |
| 3   | 300   | 200            |
| 4   | 400   | 300            |

For day 4:

\\[ \frac{200+300+400}{3}=300 \\]

### **E. Seven-day moving average**

If you have exactly one row per day:

```
SELECT
    activity_date,
    daily_sales,
    AVG(daily_sales) OVER (
        ORDER BY activity_date
        ROWS BETWEEN 6 PRECEDING
                 AND CURRENT ROW
    ) AS seven_day_average
FROM daily_sales;
```

This calculates the average of up to seven rows.

**Important distinction:** This is a seven-row moving average, not necessarily a seven-calendar-day average. If dates are missing, you'll need a calendar spine first. We'll cover that later.

## **3.4.2 Gaps and islands**

Very important hard-interview pattern

This sounds complicated, but the basic idea is simple.

**Gaps** are missing values or dates.

**Islands** are consecutive values or dates grouped together.

Example:

```
1, 2, 3, 7, 8, 10, 11, 12
```

There are three islands:

```
Island 1: 1, 2, 3
Island 2: 7, 8
Island 3: 10, 11, 12
```

The gaps are:

```
4, 5, 6, 9
```

### **A. Consecutive IDs**

Suppose we have:

| id |
| -- |
| 1  |
| 2  |
| 3  |
| 7  |
| 8  |
| 10 |
| 11 |
| 12 |

A useful technique is:

\\[ \text{group key} = id - ROW\\\_NUMBER() \\]

Why?

Inside a consecutive sequence, the ID increases by one and the row number also increases by one. Their difference remains constant.

Let's calculate:

| id | row_number | id - row_number |
| -- | ---------- | --------------- |
| 1  | 1          | 0               |
| 2  | 2          | 0               |
| 3  | 3          | 0               |
| 7  | 4          | 3               |
| 8  | 5          | 3               |
| 10 | 6          | 4               |
| 11 | 7          | 4               |
| 12 | 8          | 4               |

Rows with the same difference belong to the same island.

SQL:

```
WITH numbered AS (
    SELECT
        id,
        id - ROW_NUMBER() OVER (
            ORDER BY id
        ) AS group_key
    FROM numbers
)
SELECT
    MIN(id) AS island_start,
    MAX(id) AS island_end,
    COUNT(*) AS island_length
FROM numbered
GROUP BY group_key
ORDER BY island_start;
```

Result:

| island_start | island_end | island_length |
| ------------ | ---------- | ------------- |
| 1            | 3          | 3             |
| 7            | 8          | 2             |
| 10           | 12         | 3             |

### **B. Consecutive login dates**

Now consider users logging in on consecutive dates.

We want to find each user's consecutive login streaks.

First, remove duplicate same-day events. Otherwise, multiple logins on the same day can disrupt the calculation.

```
WITH distinct_dates AS (
    SELECT DISTINCT
        user_id,
        activity_date
    FROM user_activity
),
numbered AS (
    SELECT
        user_id,
        activity_date,
        activity_date -
        (ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY activity_date
        )::INT) AS group_key
    FROM distinct_dates
)
SELECT
    user_id,
    MIN(activity_date) AS streak_start,
    MAX(activity_date) AS streak_end,
    COUNT(*) AS streak_length
FROM numbered
GROUP BY user_id, group_key
ORDER BY user_id, streak_start;
```

Why does this work?

For consecutive dates:

- The date increases by one day.
- The row number also increases by one.
- Subtracting the row number from the date gives a constant grouping key.

### **C. Find the longest streak**

Use the previous query as a CTE and sort by streak length.

```
WITH distinct_dates AS (
    SELECT DISTINCT user_id, activity_date
    FROM user_activity
),
numbered AS (
    SELECT
        user_id,
        activity_date,
        activity_date -
        (ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY activity_date
        )::INT) AS group_key
    FROM distinct_dates
),
streaks AS (
    SELECT
        user_id,
        MIN(activity_date) AS streak_start,
        MAX(activity_date) AS streak_end,
        COUNT(*) AS streak_length
    FROM numbered
    GROUP BY user_id, group_key
)
SELECT *
FROM streaks
WHERE streak_length = (
    SELECT MAX(streak_length)
    FROM streaks
);
```

This returns all streaks tied for the longest length across all users.

If you want the longest streak for each user, use a ranking function:

```
WITH distinct_dates AS (
    SELECT DISTINCT user_id, activity_date
    FROM user_activity
),
numbered AS (
    SELECT
        user_id,
        activity_date,
        activity_date -
        (ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY activity_date
        )::INT) AS group_key
    FROM distinct_dates
),
streaks AS (
    SELECT
        user_id,
        MIN(activity_date) AS streak_start,
        MAX(activity_date) AS streak_end,
        COUNT(*) AS streak_length
    FROM numbered
    GROUP BY user_id, group_key
),
ranked AS (
    SELECT
        *,
        RANK() OVER (
            PARTITION BY user_id
            ORDER BY streak_length DESC
        ) AS rnk
    FROM streaks
)
SELECT *
FROM ranked
WHERE rnk = 1;
```

### **Important edge cases**

- Remove duplicate dates before finding daily streaks.
- A single date is also a valid island of length 1.
- Partition by user if streaks must be calculated separately for each user.
- Decide how to handle missing or NULL dates.
- Use a deterministic ordering if multiple records share the same date.

## **3.4.3 Event sessionization**

Common in analytics and product companies

What is a user session?

Imagine a user opens an application and performs activities:

| user | event time |
| ---- | ---------- |
| 101  | 09:00      |
| 101  | 09:05      |
| 101  | 09:12      |
| 101  | 11:00      |
| 101  | 11:08      |
| 101  | 15:00      |

Suppose our rule is:

**If the gap between consecutive events is greater than 30 minutes, start a new session.**

Then:

- 09:00, 09:05, 09:12 → Session 1.
- 11:00, 11:08 → Session 2.
- 15:00 → Session 3.

### **Step 1 — Find the previous event**

Use `LAG()`:

```
SELECT
    user_id,
    event_time,
    LAG(event_time) OVER (
        PARTITION BY user_id
        ORDER BY event_time
    ) AS previous_event
FROM user_events;
```

### **Step 2 — Identify the start of a new session**

A new session starts when:

- There is no previous event, or
- The gap is greater than 30 minutes.

```
WITH previous_events AS (
    SELECT
        user_id,
        event_time,
        LAG(event_time) OVER (
            PARTITION BY user_id
            ORDER BY event_time
        ) AS previous_event
    FROM user_events
)
SELECT
    *,
    CASE
        WHEN previous_event IS NULL THEN 1
        WHEN event_time - previous_event > INTERVAL '30 minutes'
            THEN 1
        ELSE 0
    END AS new_session
FROM previous_events;
```

### **Step 3 — Assign session IDs**

Now calculate a cumulative sum of the new-session flag.

```
WITH previous_events AS (
    SELECT
        user_id,
        event_time,
        LAG(event_time) OVER (
            PARTITION BY user_id
            ORDER BY event_time
        ) AS previous_event
    FROM user_events
),
session_flags AS (
    SELECT
        *,
        CASE
            WHEN previous_event IS NULL THEN 1
            WHEN event_time - previous_event > INTERVAL '30 minutes'
                THEN 1
            ELSE 0
        END AS new_session
    FROM previous_events
),
session_ids AS (
    SELECT
        *,
        SUM(new_session) OVER (
            PARTITION BY user_id
            ORDER BY event_time
            ROWS BETWEEN UNBOUNDED PRECEDING
                     AND CURRENT ROW
        ) AS session_id
    FROM session_flags
)
SELECT *
FROM session_ids
ORDER BY user_id, event_time;
```

Now each event has a session ID.

### **Step 4 — Calculate session duration and event count**

```
WITH previous_events AS (
    SELECT
        user_id,
        event_time,
        LAG(event_time) OVER (
            PARTITION BY user_id
            ORDER BY event_time
        ) AS previous_event
    FROM user_events
),
session_flags AS (
    SELECT
        *,
        CASE
            WHEN previous_event IS NULL THEN 1
            WHEN event_time - previous_event > INTERVAL '30 minutes'
                THEN 1
            ELSE 0
        END AS new_session
    FROM previous_events
),
session_ids AS (
    SELECT
        *,
        SUM(new_session) OVER (
            PARTITION BY user_id
            ORDER BY event_time
            ROWS BETWEEN UNBOUNDED PRECEDING
                     AND CURRENT ROW
        ) AS session_id
    FROM session_flags
)
SELECT
    user_id,
    session_id,
    MIN(event_time) AS session_start,
    MAX(event_time) AS session_end,
    COUNT(*) AS event_count,
    MAX(event_time) - MIN(event_time) AS session_duration
FROM session_ids
GROUP BY user_id, session_id
ORDER BY user_id, session_id;
```

This is a standard sessionization pattern.

**Important:** Session duration here is the time between the first and last recorded events. It does not include an assumed inactivity timeout after the last event.

## **3.4.4 Missing dates and calendar spine**

Suppose you have daily sales:

| date  | sales |
| ----- | ----- |
| Dec 1 | 100   |
| Dec 2 | 200   |
| Dec 4 | 400   |
| Dec 6 | 600   |

Dates Dec 3 and Dec 5 are missing.

But a report needs every date, even when there were no sales.

How can we generate missing dates?

PostgreSQL provides `generate_series()`.

### **Step 1 — Generate dates**

```
SELECT generate_series(
    DATE '2026-12-01',
    DATE '2026-12-06',
    INTERVAL '1 day'
)::DATE AS activity_date;
```

Output:

```
2026-12-01
2026-12-02
2026-12-03
2026-12-04
2026-12-05
2026-12-06
```

This generated sequence is called a **calendar spine**.

### **Step 2 — LEFT JOIN actual activity**

```
WITH calendar AS (
    SELECT generate_series(
        DATE '2026-12-01',
        DATE '2026-12-06',
        INTERVAL '1 day'
    )::DATE AS activity_date
)
SELECT
    c.activity_date,
    COALESCE(s.sales, 0) AS sales
FROM calendar c
LEFT JOIN daily_sales s
    ON c.activity_date = s.activity_date
ORDER BY c.activity_date;
```

Result:

| activity_date | sales |
| ------------- | ----- |
| Dec 1         | 100   |
| Dec 2         | 200   |
| Dec 3         | 0     |
| Dec 4         | 400   |
| Dec 5         | 0     |
| Dec 6         | 600   |

Why use LEFT JOIN?

Because we want to retain every generated date, even when no actual sales record exists.

Why use COALESCE?

Because the missing sales values are NULL after the join. We want them displayed as zero.

### **Monthly calendar spine**

You can generate monthly dates too:

```
SELECT generate_series(
    DATE '2026-01-01',
    DATE '2026-12-01',
    INTERVAL '1 month'
)::DATE AS month_start;
```

Useful for:

- Monthly revenue reports.
- Daily user activity.
- Missing payment dates.
- Inventory reporting.
- Month-over-month comparisons.

## **3.4.5 Recursive CTEs**

A normal CTE creates a named intermediate result.

A recursive CTE repeatedly uses its previous result to generate the next result.

This is useful for hierarchical data.

Examples:

- Organization charts.
- Category trees.
- Folder structures.
- Dependency graphs.
- Parent-child relationships.

### **Basic structure**

```
WITH RECURSIVE cte_name AS (
    -- Anchor query
    SELECT ...

    UNION ALL

    -- Recursive query
    SELECT ...
    FROM some_table
    JOIN cte_name
        ON ...
)
SELECT *
FROM cte_name;
```

There are two important parts:

**1. Anchor query**

Provides the starting rows.

**2. Recursive member**

Uses the rows already produced to find the next level.

### **Example: Organization hierarchy**

Suppose:

**employees**

| employee_id | name    | manager_id |
| ----------- | ------- | ---------- |
| 1           | Ravi    | NULL       |
| 2           | Priya   | 1          |
| 3           | Karthik | 1          |
| 4           | Ananya  | 2          |
| 5           | Rahul   | 3          |

We want to find everyone under Ravi.

```
WITH RECURSIVE employee_hierarchy AS (
    -- Anchor: start with Ravi
    SELECT
        employee_id,
        name,
        manager_id,
        0 AS depth
    FROM employees
    WHERE employee_id = 1

    UNION ALL

    -- Recursive member: find direct reports
    SELECT
        e.employee_id,
        e.name,
        e.manager_id,
        h.depth + 1
    FROM employees e
    JOIN employee_hierarchy h
        ON e.manager_id = h.employee_id
)
SELECT *
FROM employee_hierarchy
ORDER BY depth, employee_id;
```

Result:

| employee_id | name    | manager_id | depth |
| ----------- | ------- | ---------- | ----- |
| 1           | Ravi    | NULL       | 0     |
| 2           | Priya   | 1          | 1     |
| 3           | Karthik | 1          | 1     |
| 4           | Ananya  | 2          | 2     |
| 5           | Rahul   | 3          | 2     |

How does recursion work?

1. Start with Ravi.
2. Find employees whose manager is Ravi.
3. Find employees whose manager is one of those employees.
4. Continue until there are no more matches.

### **Depth limit**

You can stop recursion at a particular level:

```
...
WHERE h.depth < 5
```

Add this condition to the recursive member.

### **Cycle prevention**

Hierarchical data can contain cycles if the underlying data is invalid.

For example:

- Employee 1 reports to employee 2.
- Employee 2 reports to employee 1.

The recursive query could continue indefinitely without cycle handling or a depth limit.

A simple path-based prevention approach:

```
WITH RECURSIVE hierarchy AS (
    SELECT
        employee_id,
        name,
        manager_id,
        ARRAY[employee_id] AS path
    FROM employees
    WHERE employee_id = 1

    UNION ALL

    SELECT
        e.employee_id,
        e.name,
        e.manager_id,
        h.path || e.employee_id
    FROM employees e
    JOIN hierarchy h
        ON e.manager_id = h.employee_id
    WHERE NOT e.employee_id = ANY(h.path)
)
SELECT *
FROM hierarchy;
```

The path stores IDs already visited. The recursive member refuses to revisit an ID in the current path.

## **3.4.6 Advanced analytical query patterns**

Now let's cover the remaining advanced patterns.

### **A. Median using PERCENTILE_CONT(0.5)**

The median is the middle value after sorting.

Example:

```
10, 20, 30, 40, 50
```

Median = 30.

For an even number of values:

```
10, 20, 30, 40
```

Median = average of 20 and 30 = 25.

PostgreSQL provides `PERCENTILE_CONT()`.

```
SELECT
    PERCENTILE_CONT(0.5)
    WITHIN GROUP (ORDER BY salary) AS median_salary
FROM employees;
```

`0.5` means the 50th percentile.

`PERCENTILE_CONT` calculates a continuous percentile and interpolates when the requested position falls between two values.

### **Median per department**

```
SELECT
    department,
    PERCENTILE_CONT(0.5)
        WITHIN GROUP (ORDER BY salary) AS median_salary
FROM employees
GROUP BY department;
```

This calculates the median salary separately for each department.

### **B. Median from a frequency table**

Sometimes data is stored as values and their frequencies instead of individual rows.

Example:

| value | frequency |
| ----- | --------- |
| 10    | 2         |
| 20    | 3         |
| 30    | 1         |

This represents:

```
10, 10, 20, 20, 20, 30
```

One way to calculate the median is to expand the values using `generate_series()`:

```
WITH expanded AS (
    SELECT
        f.value
    FROM frequency_table f
    CROSS JOIN LATERAL
        generate_series(1, f.frequency)
)
SELECT
    PERCENTILE_CONT(0.5)
    WITHIN GROUP (ORDER BY value) AS median
FROM expanded;
```

`LATERAL` allows the `generate_series()` expression to use the current frequency row.

For large frequencies, expanding every value may be expensive. A more advanced approach calculates the middle positions using cumulative frequencies without creating every repeated row. But this expansion technique is useful for understanding the idea.

### **C. Next-day user retention**

This is a common product analytics question.

Suppose a user is active on December 1. Did they return on December 2?

Retention:

\\[ \text{Next-day retention} = \frac{\text{Users active on both day 1 and day 2}} {\text{Users active on day 1}} \times 100 \\]

First, remove duplicate user activity on the same day:

```
WITH activity AS (
    SELECT DISTINCT
        user_id,
        activity_date
    FROM user_activity
)
SELECT
    a.activity_date,
    COUNT(*) AS active_users,
    COUNT(b.user_id) AS retained_users,
    COUNT(b.user_id) * 100.0
        / NULLIF(COUNT(*), 0) AS retention_percentage
FROM activity a
LEFT JOIN activity b
    ON a.user_id = b.user_id
   AND b.activity_date = a.activity_date + 1
GROUP BY a.activity_date
ORDER BY a.activity_date;
```

How it works:

1. `a` represents users active on a particular day.
2. `b` searches for the same user on the next day.
3. LEFT JOIN preserves the original day's users.
4. `COUNT(b.user_id)` counts those who returned.
5. Divide by the original active users.

This is next-day retention.

### **D. Consecutive purchase patterns**

Suppose a customer purchased on:

```
Dec 1
Dec 2
Dec 3
Dec 6
```

You can use the gaps-and-islands technique to find consecutive purchase periods.

The same approach works for:

- Daily logins.
- Consecutive order days.
- Consecutive subscriptions.
- Consecutive active dates.

### **E. Greedy/cumulative capacity allocation**

Suppose a warehouse has capacity for 100 units.

Orders arrive in priority order:

| order_id | quantity |
| -------- | -------- |
| 1        | 30       |
| 2        | 40       |
| 3        | 50       |
| 4        | 20       |

We want to accept orders while the cumulative quantity does not exceed capacity.

Running total:

| order_id | quantity | cumulative |
| -------- | -------- | ---------- |
| 1        | 30       | 30         |
| 2        | 40       | 70         |
| 3        | 50       | 120        |
| 4        | 20       | 140        |

The first two orders fit. The third would exceed capacity.

Query:

```
WITH allocation AS (
    SELECT
        order_id,
        quantity,
        SUM(quantity) OVER (
            ORDER BY order_id
            ROWS BETWEEN UNBOUNDED PRECEDING
                     AND CURRENT ROW
        ) AS cumulative_quantity
    FROM warehouse_orders
)
SELECT *
FROM allocation
WHERE cumulative_quantity <= 100;
```

Result: orders 1 and 2.

This is a simple greedy cumulative-allocation pattern.

Important: This solution accepts a prefix of orders in the chosen order. It does not search for the mathematically best combination of orders. If the problem permits skipping a large order to fit later smaller orders, that's a different optimization problem.

### **F. Tie-safe rankings and multi-level maximums**

Suppose you want the highest-paid employee in each department, retaining ties.

```
SELECT *
FROM (
    SELECT
        *,
        RANK() OVER (
            PARTITION BY department
            ORDER BY salary DESC
        ) AS rnk
    FROM employees
) ranked
WHERE rnk = 1;
```

If two employees share the highest salary, both are returned.

For multiple levels, you can combine partitions and ordering.

Example: Find the top two transactions per user, ordered by amount:

```
WITH ranked AS (
    SELECT
        *,
        DENSE_RANK() OVER (
            PARTITION BY user_id
            ORDER BY amount DESC
        ) AS amount_rank
    FROM transactions
)
SELECT *
FROM ranked
WHERE amount_rank <= 2;
```

# **Part 3 — Solve all 13 problem-solving questions**

Now let's put everything together. These are the types of questions where interviewers expect you to combine multiple SQL concepts.

## **Problem 1 — Find the second-highest salary in each department**

**Concepts:** `DENSE_RANK()`, `PARTITION BY`.

```
WITH ranked AS (
    SELECT
        name,
        department,
        salary,
        DENSE_RANK() OVER (
            PARTITION BY department
            ORDER BY salary DESC
        ) AS rnk
    FROM employees
)
SELECT *
FROM ranked
WHERE rnk = 2;
```

Why `DENSE_RANK()`?

Because we want the second-highest distinct salary in each department.

## **Problem 2 — Find the top three salaries per department**

**Concepts:** `ROW_NUMBER()` vs `DENSE_RANK()`.

If you want exactly three employees at most per department:

```
WITH ranked AS (
    SELECT
        *,
        ROW_NUMBER() OVER (
            PARTITION BY department
            ORDER BY salary DESC, employee_id
        ) AS rn
    FROM employees
)
SELECT *
FROM ranked
WHERE rn <= 3;
```

If you want everyone whose salary falls within the top three distinct salary levels:

```
WITH ranked AS (
    SELECT
        *,
        DENSE_RANK() OVER (
            PARTITION BY department
            ORDER BY salary DESC
        ) AS rnk
    FROM employees
)
SELECT *
FROM ranked
WHERE rnk <= 3;
```

Understand the wording of the question before choosing the function.

## **Problem 3 — Find each user's latest transaction**

```
WITH ranked AS (
    SELECT
        *,
        ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY transaction_time DESC, transaction_id DESC
        ) AS rn
    FROM transactions
)
SELECT *
FROM ranked
WHERE rn = 1;
```

`PARTITION BY user_id` makes each user's ranking independent.

## **Problem 4 — Find the third transaction for every user**

```
WITH ranked AS (
    SELECT
        *,
        ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY transaction_time, transaction_id
        ) AS rn
    FROM transactions
)
SELECT *
FROM ranked
WHERE rn = 3;
```

Here, the third transaction means the third chronological transaction, not the third-highest amount.

## **Problem 5 — Find users active for three consecutive days**

```
WITH distinct_dates AS (
    SELECT DISTINCT
        user_id,
        activity_date
    FROM user_activity
),
numbered AS (
    SELECT
        user_id,
        activity_date,
        activity_date -
        ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY activity_date
        )::INT AS group_key
    FROM distinct_dates
),
streaks AS (
    SELECT
        user_id,
        MIN(activity_date) AS start_date,
        MAX(activity_date) AS end_date,
        COUNT(*) AS consecutive_days
    FROM numbered
    GROUP BY user_id, group_key
)
SELECT *
FROM streaks
WHERE consecutive_days >= 3;
```

This returns streaks of at least three consecutive days.

## **Problem 6 — Calculate a seven-day moving average**

If the table has one row per calendar day:

```
SELECT
    activity_date,
    daily_sales,
    AVG(daily_sales) OVER (
        ORDER BY activity_date
        ROWS BETWEEN 6 PRECEDING
                 AND CURRENT ROW
    ) AS moving_average
FROM daily_sales;
```

This calculates the average of the current row and previous six rows.

If some dates are missing, first generate a calendar spine and fill missing sales with zero. Otherwise, the result is a seven-row average, not necessarily a seven-calendar-day average.

## **Problem 7 — Find the longest consecutive login streak**

```
WITH distinct_dates AS (
    SELECT DISTINCT
        user_id,
        activity_date
    FROM user_activity
),
numbered AS (
    SELECT
        user_id,
        activity_date,
        activity_date -
        ROW_NUMBER() OVER (
            PARTITION BY user_id
            ORDER BY activity_date
        )::INT AS group_key
    FROM distinct_dates
),
streaks AS (
    SELECT
        user_id,
        MIN(activity_date) AS start_date,
        MAX(activity_date) AS end_date,
        COUNT(*) AS streak_length
    FROM numbered
    GROUP BY user_id, group_key
),
ranked AS (
    SELECT
        *,
        RANK() OVER (
            PARTITION BY user_id
            ORDER BY streak_length DESC
        ) AS rnk
    FROM streaks
)
SELECT *
FROM ranked
WHERE rnk = 1;
```

This finds each user's longest streak, retaining ties.

## **Problem 8 — Identify duplicate payments within ten minutes**

Suppose a payment table contains:

| payment_id | user_id | amount | payment_time |
| ---------- | ------- | ------ | ------------ |
| 1          | 101     | 500    | 09:00        |
| 2          | 101     | 500    | 09:05        |
| 3          | 101     | 500    | 09:30        |
| 4          | 102     | 800    | 10:00        |

We want pairs of payments by the same user, with the same amount, within ten minutes.

```
SELECT
    p1.user_id,
    p1.payment_id AS payment_1,
    p2.payment_id AS payment_2,
    p1.amount,
    p1.payment_time AS time_1,
    p2.payment_time AS time_2
FROM payments p1
JOIN payments p2
    ON p1.user_id = p2.user_id
   AND p1.amount = p2.amount
   AND p1.payment_id < p2.payment_id
   AND p2.payment_time >= p1.payment_time
   AND p2.payment_time <=
       p1.payment_time + INTERVAL '10 minutes';
```

Why `p1.payment_id < p2.payment_id`?

To avoid returning the same pair twice in reverse order.

This finds pairs, not necessarily entire duplicate-payment groups. A payment can appear in more than one pair.

## **Problem 9 — Calculate next-day user retention**

```
WITH activity AS (
    SELECT DISTINCT
        user_id,
        activity_date
    FROM user_activity
)
SELECT
    a.activity_date,
    COUNT(*) AS active_users,
    COUNT(b.user_id) AS next_day_users,
    COUNT(b.user_id) * 100.0
        / NULLIF(COUNT(*), 0) AS retention_percentage
FROM activity a
LEFT JOIN activity b
    ON a.user_id = b.user_id
   AND b.activity_date = a.activity_date + 1
GROUP BY a.activity_date
ORDER BY a.activity_date;
```

This answers:

"Of the users active on a particular date, what percentage returned the next day?"

## **Problem 10 — Generate missing dates in an activity table**

```
WITH calendar AS (
    SELECT generate_series(
        DATE '2026-12-01',
        DATE '2026-12-07',
        INTERVAL '1 day'
    )::DATE AS activity_date
)
SELECT
    c.activity_date,
    COALESCE(COUNT(a.user_id), 0) AS active_users
FROM calendar c
LEFT JOIN user_activity a
    ON c.activity_date = a.activity_date
GROUP BY c.activity_date
ORDER BY c.activity_date;
```

This produces every date in the range, even if there are no activity records.

## **Problem 11 — Find the median salary**

```
SELECT
    PERCENTILE_CONT(0.5)
    WITHIN GROUP (ORDER BY salary) AS median_salary
FROM employees;
```

For the median in each department:

```
SELECT
    department,
    PERCENTILE_CONT(0.5)
        WITHIN GROUP (ORDER BY salary) AS median_salary
FROM employees
GROUP BY department;
```

## **Problem 12 — Calculate each user's session boundaries**

Assume a session starts whenever the gap between consecutive events exceeds 30 minutes.

```
WITH previous_events AS (
    SELECT
        user_id,
        event_time,
        LAG(event_time) OVER (
            PARTITION BY user_id
            ORDER BY event_time
        ) AS previous_event
    FROM user_events
),
flags AS (
    SELECT
        *,
        CASE
            WHEN previous_event IS NULL THEN 1
            WHEN event_time - previous_event >
                 INTERVAL '30 minutes' THEN 1
            ELSE 0
        END AS new_session
    FROM previous_events
),
sessions AS (
    SELECT
        *,
        SUM(new_session) OVER (
            PARTITION BY user_id
            ORDER BY event_time
            ROWS BETWEEN UNBOUNDED PRECEDING
                     AND CURRENT ROW
        ) AS session_id
    FROM flags
)
SELECT
    user_id,
    session_id,
    MIN(event_time) AS session_start,
    MAX(event_time) AS session_end,
    COUNT(*) AS event_count
FROM sessions
GROUP BY user_id, session_id
ORDER BY user_id, session_id;
```

This identifies each session's beginning, end and number of events.

## **Problem 13 — Find the maximum cumulative allocation that fits within capacity**

Suppose capacity is 100 and orders must be considered in ascending order of `order_id`.

```
WITH allocation AS (
    SELECT
        order_id,
        quantity,
        SUM(quantity) OVER (
            ORDER BY order_id
            ROWS BETWEEN UNBOUNDED PRECEDING
                     AND CURRENT ROW
        ) AS cumulative_quantity
    FROM warehouse_orders
)
SELECT *
FROM allocation
WHERE cumulative_quantity <= 100;
```

This accepts the largest prefix of orders that fits the capacity.

Remember: this assumes we must accept orders in the specified order and cannot skip an order to fit later ones.

# **Part 4 — Common interview mistakes**

These are worth revising before interviews.

| Mistake                                                               | Correct understanding                           |
| --------------------------------------------------------------------- | ----------------------------------------------- |
| Using GROUP BY when individual rows must remain                       | Use window functions                            |
| Confusing ROW_NUMBER and DENSE_RANK                                   | Decide whether ties should share ranks          |
| Using ROW_NUMBER without deterministic ordering                       | Add a unique tie-breaker                        |
| Forgetting PARTITION BY                                               | Rankings may become global instead of per group |
| Assuming window ORDER BY sorts final output                           | Add outer ORDER BY                              |
| Forgetting the frame in LAST_VALUE                                    | Specify `UNBOUNDED FOLLOWING` when needed       |
| Assuming ROWS 6 PRECEDING means seven calendar days                   | It means seven rows including current row       |
| Not removing duplicate activity dates before streak calculations      | Deduplicate first                               |
| Forgetting to reset session IDs per user                              | Use `PARTITION BY user_id`                      |
| Generating dates but not preserving them                              | Use LEFT JOIN                                   |
| Counting NULLs as zero automatically                                  | Use COALESCE where appropriate                  |
| Using recursion without cycle handling                                | Add path tracking or a suitable depth limit     |
| Assuming cumulative allocation finds the globally optimal combination | It only handles the specified greedy order      |

# **Part 5 — Practice assignment**

Try these yourself before looking at the solutions again.

**Part 3 practice checklist**

0/12

**1. Find the highest-paid employee in each department. Return everyone tied for the highest salary.**

RANK

**2. Find the fourth transaction of each user in chronological order.**

ROW_NUMBER

**3. Show each employee's salary and the difference between their salary and their department's average.**

Window AVG

**4. Show each transaction and the previous transaction amount for the same user.**

LAG

**5. Calculate the cumulative amount spent by every user.**

Running SUM

**6. Find the start and end dates of every consecutive activity streak of at least two days.**

Gaps and islands

**7. Create a new session whenever a user's inactivity exceeds 15 minutes.**

Sessionization

**8. Generate every date in a month and display zero for days without activity.**

generate_series

**9. Find the median transaction amount for each user.**

PERCENTILE_CONT

**10. Find all employees reporting directly or indirectly to a particular manager.**

Recursive CTE

**11. Find customers who were active on one day and returned the following day.**

Retention

**12. Find the first and last event time for every user session.**

LAG + cumulative SUM

# **Part 6 — Interview revision questions**

Make sure you can explain these without looking at the notes.

1. What is a window function?
2. What is the difference between GROUP BY and PARTITION BY?
3. What is the difference between ROW_NUMBER, RANK and DENSE_RANK?
4. What does NTILE do?
5. What is a window frame?
6. What is the difference between ROWS and RANGE?
7. What is the default window frame when ORDER BY is used?
8. Why can LAST_VALUE return the current row?
9. What is the difference between LAG and LEAD?
10. What is the difference between a running total and a moving average?
11. What are gaps and islands?
12. How does the `id - ROW_NUMBER()` trick group consecutive IDs?
13. What is sessionization?
14. How can you detect a new user session?
15. What is a calendar spine?
16. What does `generate_series()` do?
17. What are the anchor and recursive members of a recursive CTE?
18. What is `PERCENTILE_CONT(0.5)`?
19. How do you calculate next-day retention?
20. What is the difference between greedy cumulative allocation and globally optimal allocation?

# **Part 7 — Final revision sheet**

| Topic                 | Key concept                                            |
| --------------------- | ------------------------------------------------------ |
| Window function       | Calculates across related rows without collapsing them |
| `OVER()`              | Defines the window                                     |
| `PARTITION BY`        | Divides rows into independent windows                  |
| Window `ORDER BY`     | Determines ordering inside the window                  |
| Window frame          | Determines which rows participate in the calculation   |
| `ROWS`                | Uses physical row positions                            |
| `RANGE`               | Uses ordering values and peer groups                   |
| `ROW_NUMBER()`        | Unique sequential numbers                              |
| `RANK()`              | Ties share rank; gaps follow                           |
| `DENSE_RANK()`        | Ties share rank; no gaps                               |
| `NTILE()`             | Divides rows into buckets                              |
| Top-N per group       | Rank inside each partition and filter outside          |
| `DISTINCT ON`         | PostgreSQL-specific first row per group                |
| `LAG()`               | Previous row's value                                   |
| `LEAD()`              | Next row's value                                       |
| `FIRST_VALUE()`       | First value in frame                                   |
| `LAST_VALUE()`        | Last value in frame                                    |
| `NTH_VALUE()`         | Value at a specified position in frame                 |
| Running total         | Cumulative SUM                                         |
| Moving average        | AVG over a sliding frame                               |
| Gaps and islands      | Identify consecutive groups                            |
| Sessionization        | Group events based on inactivity gaps                  |
| Calendar spine        | Generate complete date ranges                          |
| `generate_series()`   | Generate sequential values                             |
| Recursive CTE         | Traverse hierarchical relationships                    |
| `PERCENTILE_CONT()`   | Calculate continuous percentiles, including median     |
| Retention             | Measure whether users return                           |
| Cumulative allocation | Keep rows whose running total fits capacity            |

## **Where you are in the six-part SQL preparation**

## **SQL preparation progress**

**Part 1 — SQL foundations**

Completed

**Part 2 — Joins and aggregation**

Completed

**Part 3 — Window functions**

Current part

**Part 4 — Transactions and concurrency**

Upcoming

**Part 5 — Performance and indexing**

Upcoming

**Part 6 — SQL with Java and Spring**

Upcoming

## **What comes next — Part 4 of 6**

**Transactional SQL, Concurrency and Schema Design**

We'll cover:

- INSERT, UPDATE, DELETE and RETURNING.
- UPSERT using `ON CONFLICT`.
- Transactions and safe writes.
- `SELECT ... FOR UPDATE` and `FOR SHARE`.
- `NOWAIT` and `SKIP LOCKED`.
- Race conditions and deadlocks.
- Booking, payment and inventory examples.
- Schema design for real applications.
- PostgreSQL vs MySQL differences.

**My recommendation:** Spend extra practice time on `ROW_NUMBER`, `DENSE_RANK`, `LAG`, running totals, gaps and islands, and sessionization. These patterns are especially useful because many difficult SQL questions are combinations of just these building blocks.

Once you've completed the notes and exercises, tell me **"Part 3 completed"**, and we'll continue with Part 4.