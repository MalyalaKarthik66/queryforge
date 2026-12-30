# **SQL — Part 5 of 6**

## **SQL Performance, Indexing, Execution Plans and Pagination**

Parts 1–4 completed

In Parts 1–4, you learned how to write SQL queries, combine tables, solve analytical problems, and safely modify data.

Now we'll focus on a different question:

**Your SQL query gives the correct result, but how do you make it fast when the database contains millions or billions of rows?**

For example, imagine an e-commerce application with:

- 10 million customers.
- 100 million orders.
- 500 million order items.

A query that works perfectly with 100 rows may become very slow with 100 million rows.

In this part, we'll learn how PostgreSQL finds data, chooses indexes, executes joins, analyses query plans and handles large datasets.

We'll use PostgreSQL as the primary database.

# **5.1 SARGable predicates and index-friendly queries**

## **1. First understand what an index does**

Imagine you have a table containing 1 million employees.

```
SELECT *
FROM employees
WHERE employee_id = 50000;
```

Without an index, PostgreSQL may need to examine many rows to find employee 50000.

This is called a **Sequential Scan**.

An index is a separate data structure that helps PostgreSQL locate matching rows without examining the entire table in many cases.

For example:

```
CREATE INDEX idx_employee_id
ON employees(employee_id);
```

Now PostgreSQL has an index it can consider for this query.

Think of an index like the index at the back of a textbook:

- Without an index, you may search page by page.
- With an index, you can jump towards the required topic.

[COMP 163 - Database Management Systems](https://images.openai.com/static-rsc-4/EWh8Z3uSHgbaTcVFsk9AdOro0zWxtBHvDwy-t7rViNilvrTfH9lbUqTlawYTacxWMw0lg7Scr3RB14wSDYor7QfDKMC2OaAiT_jaLq_O9fGsvuek0u4bdl3QWnCc9LTCX_brpRg81acj857undUwE1x-HupPIHU0ifiTTBz7XYM?purpose=inline)

[se4cps.github.io](https://se4cps.github.io/lab/comp-163/?utm_source=chatgpt.com)

## **2. What is SARGable?**

SARGable stands for **Search ARGument ABLE**.

A query predicate is SARGable when it allows the database to use an index efficiently to locate matching rows.

Let's understand with examples.

### **Example 1: Function applied to an indexed column**

Suppose we have:

```
CREATE INDEX idx_orders_date
ON orders(order_date);
```

Consider:

```
SELECT *
FROM orders
WHERE EXTRACT(YEAR FROM order_date) = 2026;
```

The problem is that we are applying a function to `order_date`.

The normal B-tree index is ordered by the original date values, not directly by the result of `EXTRACT(YEAR ...)`.

PostgreSQL may therefore need to examine many rows.

A better query is:

```
SELECT *
FROM orders
WHERE order_date >= DATE '2026-01-01'
  AND order_date < DATE '2027-01-01';
```

Why is this better?

We are comparing the original indexed column directly against a range.

**Comparison**

Less index-friendly

```
WHERE EXTRACT(YEAR FROM order_date) = 2026
```

More index-friendly

```
WHERE order_date >= DATE '2026-01-01'
  AND order_date < DATE '2027-01-01'
```

The second query also works correctly if `order_date` is a timestamp, because the upper bound is exclusive.

### **Example 2: LOWER() applied to a column**

Suppose we have an email column and an ordinary index:

```
CREATE INDEX idx_users_email
ON users(email);
```

Query:

```
SELECT *
FROM users
WHERE LOWER(email) = 'rahul@gmail.com';
```

Here, `LOWER()` is applied to the column.

The ordinary index on `email` may not directly support this expression.

**Option 1: Create an expression index**

```
CREATE INDEX idx_users_lower_email
ON users(LOWER(email));
```

Now PostgreSQL can consider this index for:

```
SELECT *
FROM users
WHERE LOWER(email) = 'rahul@gmail.com';
```

**Option 2: Store normalized values**

You can store emails in a consistent lowercase format and query the stored value directly, if that matches your application's requirements.

### **Example 3: Leading wildcard**

Suppose:

```
SELECT *
FROM users
WHERE name LIKE '%rahul%';
```

We are searching for `rahul` anywhere inside the name.

A normal B-tree index generally cannot efficiently support this leading-wildcard search.

Compare:

```
WHERE name LIKE 'rahul%'
```

This is a prefix search. A B-tree index may support it, depending on the collation and operator class.

But:

```
WHERE name LIKE '%rahul%'
```

is a substring search and usually needs a different approach.

### **PostgreSQL solution: pg_trgm**

PostgreSQL provides the `pg_trgm` extension for trigram-based text searching.

```
CREATE EXTENSION IF NOT EXISTS pg_trgm;
```

Create an index:

```
CREATE INDEX idx_users_name_trgm
ON users
USING GIN (name gin_trgm_ops);
```

Now PostgreSQL can consider this index for substring matching:

```
SELECT *
FROM users
WHERE name ILIKE '%rahul%';
```

Trigram indexes can also help with similarity searches and fuzzy matching.

### **Example 4: Arithmetic applied to an indexed column**

Suppose:

```
CREATE INDEX idx_products_price
ON products(price);
```

Query:

```
SELECT *
FROM products
WHERE price * 1.18 > 1000;
```

We are performing arithmetic on the indexed column.

We can rewrite it:

```
SELECT *
FROM products
WHERE price > 1000 / 1.18;
```

Now the indexed column is directly compared with a calculated constant.

Be careful with numeric precision and rounding if this represents a real business rule.

### **Example 5: Implicit type conversions**

Suppose `user_id` is a BIGINT:

```
SELECT *
FROM users
WHERE user_id = '100';
```

PostgreSQL may convert the string literal to the column's type.

But applying a cast or function to the indexed column itself can prevent ordinary index usage:

```
WHERE user_id::TEXT = '100';
```

Prefer comparing values using compatible types:

```
WHERE user_id = 100;
```

### **Example 6: OR conditions across columns**

Suppose you have separate indexes:

```
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_phone ON users(phone);
```

Query:

```
SELECT *
FROM users
WHERE email = 'rahul@gmail.com'
   OR phone = '9999999999';
```

Is this necessarily bad?

No.

PostgreSQL may use a `BitmapOr` operation to combine results from multiple indexes.

But some complex `OR` conditions can make index usage less efficient.

You can sometimes rewrite a query using `UNION`:

```
SELECT *
FROM users
WHERE email = 'rahul@gmail.com'

UNION

SELECT *
FROM users
WHERE phone = '9999999999';
```

`UNION` removes duplicates. This rewrite is not automatically faster; compare execution plans before choosing it.

## **3. When should you use expression indexes?**

An expression index stores the result of an expression rather than simply indexing the original column.

Example:

```
CREATE INDEX idx_lower_email
ON users(LOWER(email));
```

It is useful when your queries repeatedly use the same expression:

```
SELECT *
FROM users
WHERE LOWER(email) = 'rahul@gmail.com';
```

Other examples include:

```
CREATE INDEX idx_order_month
ON orders(DATE_TRUNC('month', order_date));
```

Expression indexes need maintenance when indexed values change, just like ordinary indexes.

## **4. PostgreSQL full-text search**

For searching actual words and documents, PostgreSQL also provides full-text search.

Example:

```
SELECT *
FROM articles
WHERE to_tsvector('english', content)
      @@ plainto_tsquery('english', 'database performance');
```

An index can speed this up:

```
CREATE INDEX idx_articles_content
ON articles
USING GIN (to_tsvector('english', content));
```

Use the right approach:

| Requirement               | Suitable approach                 |
| ------------------------- | --------------------------------- |
| Exact equality            | B-tree                            |
| Prefix search             | B-tree in suitable configurations |
| Substring search          | `pg_trgm`                         |
| Fuzzy text matching       | `pg_trgm`                         |
| Search words in documents | Full-text search                  |

**Remember:** An index does not guarantee a faster query. It gives PostgreSQL another possible way to execute it.

# **5.2 Composite, covering and partial indexes**

This is one of the most important sections for backend interviews.

## **1. Composite indexes**

A composite index is an index created on multiple columns.

Example:

```
CREATE INDEX idx_orders_customer_status
ON orders(customer_id, status);
```

This index contains both columns.

Consider:

```
SELECT *
FROM orders
WHERE customer_id = 101
  AND status = 'DELIVERED';
```

This is a good match for the composite index.

But why does column order matter?

## **2. Leftmost-prefix principle**

Consider:

```
CREATE INDEX idx_orders
ON orders(customer_id, status, created_at);
```

The index is ordered by:

1. `customer_id`
2. `status` within each customer
3. `created_at` within each customer and status

Think of it like sorting a spreadsheet:

First sort by customer, then by status, then by date.

[九个实验：MySQL 联合索引的最左匹配原则-腾讯云开发者社区-腾讯云](https://images.openai.com/static-rsc-4/zqj8g5qbxpcVF2VtyKSZpEbCsRUetox9TrkKc05oa0fzMcLnv6EAcrcB4Oty7-EHqfu8y-syRjwM3Rxp-2-74J77k1imnN5rGk-hn1_DnTGYDHfhfeIjW7ApimT6ud-rd9Y_gU7jtUkKMztQPY6Bh5woZt_S_S_kN3yxDOWMxxk?purpose=inline)

[cloud.tencent.com](https://cloud.tencent.com/developer/article/2334796?utm_source=chatgpt.com)

Let's examine different queries.

| Query conditions                                             | Can the index help?        |
| ------------------------------------------------------------ | -------------------------- |
| `customer_id = 101`                                          | Yes                        |
| `customer_id = 101 AND status = 'PAID'`                      | Yes                        |
| `customer_id = 101 AND status = 'PAID' AND created_at > ...` | Yes                        |
| `status = 'PAID'` only                                       | Usually not as efficiently |
| `created_at > ...` only                                      | Usually not as efficiently |

Why?

Because the first column is `customer_id`.

The index is primarily organized around that leading column.

**Important:** PostgreSQL may sometimes use skip scan on multicolumn B-tree indexes, including in PostgreSQL 18, when the leading column has a small number of distinct values and the planner estimates that it is beneficial. So the leftmost-prefix principle is a useful rule, not an absolute restriction.

## **3. Equality, range and sorting**

Suppose your application frequently runs:

```
SELECT *
FROM orders
WHERE customer_id = 101
  AND status = 'PAID'
  AND created_at >= TIMESTAMPTZ '2026-01-01 00:00:00+05:30'
ORDER BY created_at DESC;
```

A suitable index:

```
CREATE INDEX idx_orders_customer_status_date
ON orders(customer_id, status, created_at DESC);
```

A useful general approach:

1. Put frequently filtered equality columns first.
2. Put range or sorting columns after them.
3. Consider the actual query patterns and data distribution.

This is a guideline, not a universal formula. The correct column order depends on the queries you need to support.

## **4. Covering indexes**

Suppose we frequently execute:

```
SELECT order_id, created_at
FROM orders
WHERE customer_id = 101;
```

We can create:

```
CREATE INDEX idx_orders_customer_cover
ON orders(customer_id)
INCLUDE (order_id, created_at);
```

Here:

- `customer_id` is an index key.
- `order_id` and `created_at` are included as extra stored values.

These included columns are not used to order the index or perform ordinary B-tree searches. They are there to help return the requested data.

This is called a **covering index** for that query.

## **5. Index-only scans**

Normally, PostgreSQL may need to:

1. Search the index.
2. Find the corresponding heap tuple.
3. Read the required columns from the heap.

With an index-only scan, PostgreSQL can potentially get all requested values from the index itself.

[15 - PostgreSQL 17 Performance Tuning: Index Scans vs. Index-Only Scans | by Jeyaram Ayyalusamy | Medium](https://images.openai.com/static-rsc-4/KkK1FYNKQJMsqELJr4rKbQwN4yfQ95ZsUtk5vJJ3xa3RoSAUzvOaAN-MvkSQt9PHzp-437eTfFZ9ANdk2QduYfMl5Vet7SPCrwUsw3lqJdkZzBSIftwBRvFgzTC_K7zUx6RUElx8qT651E2u_nZY7tT5mFfT7LOW-r3yZIUBJHQ?purpose=inline)

[medium.com](https://medium.com/%40jramcloud1/15-postgresql-17-performance-tuning-index-scans-vs-index-only-scans-f85bcf0a715c?utm_source=chatgpt.com)

But there is an important PostgreSQL detail.

### **Visibility Map**

PostgreSQL uses a Visibility Map to track whether heap pages are all-visible to transactions.

If a heap page is marked all-visible, PostgreSQL can often return the index values without visiting the heap.

If the page is not marked all-visible, PostgreSQL may still need to visit the heap to check tuple visibility.

This is why an `Index Only Scan` can still show heap fetches in its execution plan.

You learned about the Visibility Map and VACUUM in DBMS Response 3.

**Remember:** An index-only scan is possible when the index contains the required values, but it is not guaranteed to avoid all heap visits.

## **6. Partial indexes**

A partial index stores entries only for rows satisfying a condition.

Suppose 95% of orders are completed, and your application frequently checks pending orders.

```
CREATE INDEX idx_pending_orders
ON orders(created_at)
WHERE status = 'PENDING';
```

This index contains only pending orders.

Query:

```
SELECT *
FROM orders
WHERE status = 'PENDING'
ORDER BY created_at;
```

PostgreSQL can consider the smaller partial index.

Advantages:

- Smaller index.
- Less storage.
- Less index maintenance for rows outside the condition.

The query must contain a condition PostgreSQL can recognize as implying the partial-index predicate. Parameterized queries and generic plans can sometimes make this harder for the planner to prove.

## **7. Index selectivity and cardinality**

These two concepts are important when choosing indexes.

**Cardinality**: How many distinct values a column contains.

**Selectivity**: How much a condition narrows down the rows.

Example:

Suppose a table has 1 million rows.

| Column  | Example distinct values |
| ------- | ----------------------- |
| user_id | 1,000,000               |
| email   | 1,000,000               |
| gender  | 3                       |
| status  | 4                       |

Filtering by a unique `user_id` usually selects very few rows.

Filtering by `status = 'ACTIVE'` may return a large portion of the table.

An index on a highly selective column is often useful for equality searches.

But a low-selectivity column can still be useful in a composite or partial index. Never choose indexes using cardinality alone.

## **8. Read performance versus write amplification**

Indexes improve certain reads, but they also have a cost.

Imagine a table has ten indexes.

When you insert a row, PostgreSQL may need to update the table and maintain all applicable indexes.

This means:

- More disk space.
- More work during INSERT.
- More work during DELETE.
- More work during updates to indexed columns.
- More maintenance and vacuum work.

**Index trade-off**

**Advantages**

- Faster supported reads
- Faster lookups
- Better sorting in suitable queries

**Costs**

- More storage
- Slower writes
- More maintenance

Don't create an index for every column. Create indexes for important, frequently executed query patterns.

## **9. CREATE INDEX CONCURRENTLY**

Normal index creation:

```
CREATE INDEX idx_orders_customer
ON orders(customer_id);
```

This can block writes to the table while the index is being built.

For a production table that needs to remain writable, PostgreSQL provides:

```
CREATE INDEX CONCURRENTLY idx_orders_customer
ON orders(customer_id);
```

It allows normal INSERT, UPDATE and DELETE operations to continue during most of the index build.

Important:

- It takes longer and does more work than a normal index build.
- It cannot run inside a transaction block.
- It has restrictions on concurrent index operations on the same table.
- If it fails, it can leave an invalid index that may need cleanup.

## **10. How to choose an index from a query**

Suppose your backend frequently executes:

```
SELECT order_id, created_at, total_amount
FROM orders
WHERE customer_id = 101
  AND status = 'PAID'
ORDER BY created_at DESC
LIMIT 20;
```

One possible index:

```
CREATE INDEX idx_orders_customer_status_created
ON orders(customer_id, status, created_at DESC)
INCLUDE (order_id, total_amount);
```

Why?

- `customer_id` supports filtering.
- `status` supports filtering.
- `created_at DESC` supports the ordering.
- `order_id` and `total_amount` can help return the requested columns without requiring them to be index keys.

Whether PostgreSQL actually uses it depends on table size, statistics, selectivity and the cost estimate.

# **5.3 Reading EXPLAIN and understanding physical query plans**

This is probably the most important practical performance skill.

You should learn to ask PostgreSQL:

**How are you executing my query?**

PostgreSQL provides `EXPLAIN` for this.

## **1. EXPLAIN**

Suppose:

```
SELECT *
FROM employees
WHERE department_id = 10;
```

To see the planned execution:

```
EXPLAIN
SELECT *
FROM employees
WHERE department_id = 10;
```

PostgreSQL may return something like:

```
Seq Scan on employees
  (cost=0.00..35.50 rows=10 width=80)
  Filter: (department_id = 10)
```

Let's understand the output.

| Part               | Meaning                                         |
| ------------------ | ----------------------------------------------- |
| `Seq Scan`         | PostgreSQL plans to scan the table sequentially |
| `cost=0.00..35.50` | Estimated startup and total cost                |
| `rows=10`          | Estimated number of output rows                 |
| `width=80`         | Estimated average row width in bytes            |
| `Filter`           | Condition applied to the rows                   |

**Cost is not milliseconds.** It is an internal estimate used by the query planner to compare possible execution plans.

## **2. EXPLAIN ANALYZE**

`EXPLAIN` shows the plan PostgreSQL intends to use.

`EXPLAIN ANALYZE` actually executes the query and reports what happened.

```
EXPLAIN ANALYZE
SELECT *
FROM employees
WHERE department_id = 10;
```

Example output:

```
Seq Scan on employees
  (cost=0.00..35.50 rows=10 width=80)
  (actual time=0.020..0.150 rows=12 loops=1)
  Filter: (department_id = 10)
  Rows Removed by Filter: 988
Planning Time: 0.100 ms
Execution Time: 0.180 ms
```

Let's understand the important values.

| Value                  | Meaning                            |
| ---------------------- | ---------------------------------- |
| Estimated rows         | What PostgreSQL expected           |
| Actual rows            | What PostgreSQL really returned    |
| Actual time            | Time spent during execution        |
| Loops                  | Number of times this plan node ran |
| Rows Removed by Filter | Rows rejected by the filter        |
| Planning Time          | Time spent creating the plan       |
| Execution Time         | Time spent executing the query     |

Notice:

- Estimated rows = 10.
- Actual rows = 12.

The estimate is reasonably close.

But imagine PostgreSQL estimates 10 rows and actually returns 500,000. That difference may indicate inaccurate statistics or an estimation problem.

## **3. EXPLAIN (ANALYZE, BUFFERS)**

This is particularly useful for performance debugging.

```
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM orders
WHERE customer_id = 101;
```

It provides buffer information.

Important terms:

- `shared hit`: PostgreSQL found the requested page in shared buffers.
- `shared read`: PostgreSQL had to read the page into shared buffers.
- `shared dirtied`: The operation dirtied a shared buffer page.
- `shared written`: A shared buffer page was written during execution.

Example:

```
Buffers: shared hit=100 read=20
```

This means the plan reported 100 shared-buffer hits and 20 shared-buffer reads.

A buffer read does not necessarily mean a physical disk read: the operating system's filesystem cache may satisfy it.

**Remember:** Buffers help you understand how much data the query touches, not just how many milliseconds it takes.

## **4. Sequential Scan**

A Sequential Scan reads the table's heap pages and checks rows.

Example:

```
EXPLAIN ANALYZE
SELECT *
FROM employees;
```

Possible plan:

```
Seq Scan on employees
```

Is this bad?

No.

If you need most rows from a table, reading the table sequentially can be faster than finding rows through an index and then visiting many scattered heap pages.

## **5. Index Scan**

Suppose:

```
CREATE INDEX idx_employees_id
ON employees(employee_id);
```

Query:

```
EXPLAIN ANALYZE
SELECT *
FROM employees
WHERE employee_id = 100;
```

Possible plan:

```
Index Scan using idx_employees_id on employees
  Index Cond: (employee_id = 100)
```

PostgreSQL finds the matching index entry and visits the corresponding heap tuple when necessary.

## **6. Index Only Scan**

Suppose:

```
CREATE INDEX idx_employees_department_name
ON employees(department_id)
INCLUDE (name);
```

Query:

```
EXPLAIN ANALYZE
SELECT name
FROM employees
WHERE department_id = 10;
```

PostgreSQL may choose:

```
Index Only Scan using idx_employees_department_name
```

This means the index contains the needed values.

However, remember the Visibility Map: if PostgreSQL cannot establish tuple visibility from the map, it may still visit the heap.

Look for:

```
Heap Fetches: 5
```

This means five heap fetches were needed.

## **7. Bitmap Index Scan and Bitmap Heap Scan**

Imagine a query returns 20,000 rows.

A regular Index Scan may perform many individual heap lookups.

PostgreSQL can instead:

1. Use an index to identify matching tuple locations.
2. Build a bitmap of those locations.
3. Visit the relevant heap pages in a more organized way.

Example plan:

```
Bitmap Heap Scan on orders
  Recheck Cond: (customer_id = 101)
  -> Bitmap Index Scan on idx_orders_customer
       Index Cond: (customer_id = 101)
```

[Navigating PostgreSQL - Index, Index Only and Bitmap Index Scans Explained - DEV Community](https://images.openai.com/static-rsc-4/Nk67uPBVlfRDtFbHGlngJT23vTLq1jrASW7VgoCbbIaR5MFll4jH8IkCWJuB8gs7MehTRFIcapehCJJ34bBITgLiyw5si59-dScn5cNu1tu2SHiC2Zc_VE0dOYWOwrKONdVPzlajo0Q65IQ1eCLn1V7lq4c5BWftsfdL64ifLMw?purpose=inline)

[dev.to](https://dev.to/aditya999123/navigating-postgresql-index-index-only-and-bitmap-index-scans-explained-4bml?utm_source=chatgpt.com)

A Bitmap Scan is often useful when an index condition returns a moderate number of rows.

## **8. Why an index scan is not always faster**

Suppose a table has 1 million rows.

Query A:

```
SELECT *
FROM employees
WHERE employee_id = 100;
```

Only one row is required. An index is likely useful.

Query B:

```
SELECT *
FROM employees
WHERE salary > 10000;
```

Suppose 900,000 rows match.

Using an index may require:

- Reading many index entries.
- Visiting many heap pages.
- Performing many random or scattered accesses.

A Sequential Scan may be cheaper.

**Key lesson:** PostgreSQL chooses the plan with the lowest estimated cost, not the plan that uses the most indexes.

## **9. ANALYZE and stale statistics**

PostgreSQL's query planner needs information about the table's data distribution.

It uses statistics to estimate:

- Number of rows.
- Number of distinct values.
- Common values.
- Data distribution and selectivity.

Run:

```
ANALYZE employees;
```

This updates table statistics.

For example, imagine a table used to have 1,000 rows but now contains 10 million rows. If statistics are stale, the planner may make poor estimates.

PostgreSQL's Autovacuum process normally runs automatic analysis when needed, but you can run `ANALYZE` manually after major data changes.

## **10. Understanding loops**

Suppose a plan contains:

```
Nested Loop
  -> Seq Scan on departments
  -> Index Scan on employees
       loops=10
```

The inner Index Scan ran 10 times.

This often happens because the outer side returned 10 rows and PostgreSQL performed an inner lookup for each one.

When examining `EXPLAIN ANALYZE`, remember that row and timing figures for repeatedly executed nodes must be interpreted together with `loops`.

For many nodes, the displayed actual rows and time are averages per loop. Multiply by the loop count to understand the total work.

## **11. External merge sort and disk spills**

Suppose you execute:

```
SELECT *
FROM orders
ORDER BY total_amount DESC;
```

PostgreSQL needs to sort the rows.

If the sort fits in memory, it can use an in-memory sort.

If it needs more memory than allowed, it may use temporary disk files.

Example:

```
Sort
  Sort Key: total_amount DESC
  Sort Method: external merge
  Disk: 120000kB
```

This means the sort spilled to disk.

Why does it happen?

- The query processes many rows.
- The sort needs more memory than available to the operation.
- The sort uses temporary files.

PostgreSQL has a `work_mem` setting that influences memory available for operations such as sorts and hash tables.

```
SHOW work_mem;
```

You can test a different setting for your current session:

```
SET work_mem = '64MB';
```

Do not blindly increase it globally. Multiple operations and concurrent queries can each consume memory, so a large global value can create memory pressure.

## **12. Safe use of EXPLAIN ANALYZE with writes**

Be careful:

```
EXPLAIN ANALYZE
DELETE FROM orders
WHERE created_at < DATE '2020-01-01';
```

This actually executes the DELETE.

It does not merely show what would happen.

For a controlled test, use a transaction:

```
BEGIN;

EXPLAIN ANALYZE
DELETE FROM orders
WHERE created_at < DATE '2020-01-01';

ROLLBACK;
```

The DELETE executes, but the transaction is rolled back.

This is useful for testing, but remember that the statement still takes locks, generates WAL and can have side effects through external systems or non-transactional mechanisms. Never test a destructive query casually on production data.

# **5.3.2 Physical join algorithms**

You already know how to write joins. Now let's understand how PostgreSQL executes them internally.

PostgreSQL mainly uses three join algorithms:

1. Nested Loop Join.
2. Hash Join.
3. Merge Join.

## **1. Nested Loop Join**

Imagine two tables:

**departments**

| department_id | department_name |
| ------------- | --------------- |
| 10            | IT              |
| 20            | HR              |
| 30            | Sales           |

**employees**

| employee_id | name  | department_id |
| ----------- | ----- | ------------- |
| 1           | Rahul | 10            |
| 2           | Priya | 10            |
| 3           | Kiran | 20            |

Query:

```
SELECT e.name, d.department_name
FROM employees AS e
JOIN departments AS d
ON e.department_id = d.department_id;
```

A simple Nested Loop Join works conceptually like this:

```
For every employee:
    Find matching department
    Output the result
```

[Iterators and Joins - Database Systems](https://images.openai.com/static-rsc-4/JlBCkQBefIP9RYlWpmja01UQ-4aNgsVdZh4jynxp0KORBGL2VxaqAMNv-_SEDyN-6GIYnm2rN9KqHG3PmI1Ue-pqmblSLez_or35Ab3mEbHcNuKzWkO57nP_iNcWpAvLcs6zi_7K8OZ2PxfLFJ1rilDwnhz7Ol7lYrCJoka_ZJA?purpose=inline)

[cs186berkeley.net](https://cs186berkeley.net/notes/note9/?utm_source=chatgpt.com)

If the outer table has 100 rows and the inner table has 1,000 rows, a naive nested-loop implementation could compare many pairs.

But PostgreSQL can use an index on the inner table.

### **Indexed Nested Loop Join**

For each row from the outer table, PostgreSQL uses an index to find matching rows in the inner table.

This can be very efficient when:

- The outer table is small.
- The inner table has a suitable index.
- Few rows match.

## **2. Hash Join**

Hash Join is useful for joining larger datasets when a suitable hash-based strategy is cheaper.

Conceptually, PostgreSQL:

1. Builds a hash table from one input, usually the smaller input.
2. Reads the other input.
3. Looks up matching keys in the hash table.
4. Produces matching rows.

[Oracle Optimizer 관점에서 알아보는 Hash Join의 SQL 성능 저하 원인 | Vivace Log](https://images.openai.com/static-rsc-4/t9M272T9mQTNFDYe9SqURlzdfpPb79mNiwye_nOgEd41vNEdu3hmFmDSjbrzDCHWgMfDbQnNf3Dvopk6ZX_uxPu_iMAhxRkaMrYDdM50G3w8hHaZZ0QwH9zCP5VsXnbEso3RLpt0Oz1BQ6iqQx5ip0tomhCKIFLQ1Jhjmh6UvFE?purpose=inline)

[vivace-log.github.io](https://vivace-log.github.io/posts/Why-Using-Hash-Join-Cause-Perfomance-Degradation/?utm_source=chatgpt.com)

Example:

```
SELECT e.name, d.department_name
FROM employees AS e
JOIN departments AS d
ON e.department_id = d.department_id;
```

Possible plan:

```
Hash Join
  Hash Cond: (e.department_id = d.department_id)
  -> Seq Scan on employees e
  -> Hash
       -> Seq Scan on departments d
```

This is a common and useful join strategy.

### **Hash spill to disk**

What if the hash table becomes too large for the memory available to the operation?

PostgreSQL may partition the work into batches and use temporary disk files.

This is called a hash spill.

You may see information about batches and memory usage in the plan.

## **3. Merge Join**

Merge Join works by processing two inputs in sorted order.

Conceptually:

1. Sort both inputs by the join key if needed.
2. Move through both inputs in order.
3. Match rows with equal keys.

[PPT - CPS216: Advanced Database Systems Notes 06:Query Execution (Sort and Join operators) PowerPoint Presentation - ID:3343758](https://images.openai.com/static-rsc-4/zts6LefwKu3G_Yc8BHEmMF3neN2A5xZixUGZ1f-OdznK8jee-Mrd2iXs7uADGJJyp2wmGVkRZjKWIcf_L2XT41gHq9cGvbmR4L1JZCyK_ts22U4m15HlX8h8lBamdOOX9-QrgLmONUYni2xrQ1yuLK28e0phVxk-RGJNhui_dhU?purpose=inline)

[slideserve.com](https://www.slideserve.com/lamont/cps216-advanced-database-systems-notes-06-query-execution-sort-and-join-operators-powerpoint-ppt-presentation?utm_source=chatgpt.com)

Example:

```
SELECT e.name, d.department_name
FROM employees AS e
JOIN departments AS d
ON e.department_id = d.department_id;
```

Possible plan:

```
Merge Join
  Merge Cond: (e.department_id = d.department_id)
  -> Sort
       -> Seq Scan on employees e
  -> Sort
       -> Seq Scan on departments d
```

If the inputs are already suitably ordered, the sort operations may not be needed.

## **4. Compare the three join algorithms**

| Algorithm   | How it works                           | Often useful when                                   |
| ----------- | -------------------------------------- | --------------------------------------------------- |
| Nested Loop | For each outer row, find inner matches | Small outer input or indexed inner lookup           |
| Hash Join   | Build hash table, then probe it        | Larger unsorted inputs with equality joins          |
| Merge Join  | Match two sorted inputs                | Inputs are already ordered or sorting is worthwhile |

Important interview points:

- Nested Loop is not automatically bad.
- Hash Join is not automatically the best choice.
- Merge Join is not always faster because sorting can be expensive.
- PostgreSQL chooses based on estimated costs, statistics, available indexes and data size.

# **5.4 Keyset pagination versus OFFSET pagination**

This is very important for backend APIs.

Imagine a shopping application with 1 million orders.

You want to show 20 orders per page.

## **1. OFFSET pagination**

Basic query:

```
SELECT *
FROM orders
ORDER BY order_id
LIMIT 20 OFFSET 0;
```

This gets the first 20 rows.

Second page:

```
SELECT *
FROM orders
ORDER BY order_id
LIMIT 20 OFFSET 20;
```

Third page:

```
SELECT *
FROM orders
ORDER BY order_id
LIMIT 20 OFFSET 40;
```

The formula:

\\[ \text{OFFSET} = (\text{page number}-1)\times\text{page size} \\]

This is easy to implement.

### **Problem with large OFFSET**

Imagine the user wants page 50,000 with 20 rows per page.

```
SELECT *
FROM orders
ORDER BY order_id
LIMIT 20 OFFSET 999980;
```

PostgreSQL generally has to walk past a large number of earlier entries before returning the requested rows.

Even if an index supports the ordering, the database still has to advance through the skipped entries.

This can become expensive.

## **2. Problem: records changing between pages**

Imagine the user opens page 1.

It contains order IDs:

```
101, 102, 103, 104, 105
```

Before the user opens page 2, a new order with ID 100 is inserted.

The page 2 query:

```
SELECT *
FROM orders
ORDER BY order_id
LIMIT 5 OFFSET 5;
```

Now the result may include a row already seen on page 1.

Similarly, deletions can cause records to be skipped.

This is a consistency problem with offset pagination when the dataset changes between requests.

## **3. Keyset pagination (cursor pagination)**

Instead of saying "skip the first 20 rows", we say:

**Give me the next 20 rows after the last row I received.**

Suppose the first page returns:

```
101, 102, 103, 104, 105
```

The last ID is 105.

Next query:

```
SELECT *
FROM orders
WHERE order_id > 105
ORDER BY order_id
LIMIT 5;
```

This gets the next five records after 105.

We use the last row's key as the cursor.

[The SQL Query That Looks Fine and Destroys Your Server | by System Design Notes | Engineering Playbook | Mar, 2026 | Medium](https://images.openai.com/static-rsc-4/VGB_vlakKAo2E_KB1yeprxMPCo7bJHmbrEYYj9pyVCrQOLEePhhRa7oiu_NhbEi0to0IH7rEsfjhN3UNe22xrdixYumb8RsSiibNfii6rcFR3sYxNPjE_ydq6GHhcVvM_n_t8LBV32MdYs9hmERJZdlHlb-pD4b2oFRrzyYgm7w?purpose=inline)

[medium.com](https://medium.com/engineering-playbook/the-sql-query-that-looks-fine-and-destroys-your-server-bff647846fa8?utm_source=chatgpt.com)

### **Why is this faster?**

If we have an index on `order_id`, PostgreSQL can seek to values after 105 and read the next rows.

It doesn't need to walk through all earlier rows.

## **4. Composite cursor keys**

What if multiple orders have the same `created_at`?

Suppose:

| order_id | created_at |
| -------- | ---------- |
| 101      | 10:00      |
| 102      | 10:00      |
| 103      | 10:01      |
| 104      | 10:01      |

If we paginate only by `created_at`, we may skip or repeat records because multiple rows share the same timestamp.

We need a unique tie-breaker.

Use:

```
ORDER BY created_at, order_id
```

First page:

```
SELECT *
FROM orders
ORDER BY created_at, order_id
LIMIT 20;
```

Suppose the final row is:

```
created_at = 2026-12-17 10:30:00
order_id = 500
```

Next page:

```
SELECT *
FROM orders
WHERE (created_at, order_id) >
      (TIMESTAMPTZ '2026-12-17 10:30:00+05:30', 500)
ORDER BY created_at, order_id
LIMIT 20;
```

This is a PostgreSQL row comparison.

A matching index:

```
CREATE INDEX idx_orders_cursor
ON orders(created_at, order_id);
```

Now the index supports the cursor ordering and lookup.

For descending pagination, use the corresponding descending ordering and comparison, for example:

```
SELECT *
FROM orders
WHERE (created_at, order_id) <
      (TIMESTAMPTZ '2026-12-17 10:30:00+05:30', 500)
ORDER BY created_at DESC, order_id DESC
LIMIT 20;
```

## **5. OFFSET versus keyset**

| Feature                      | OFFSET                     | Keyset                            |
| ---------------------------- | -------------------------- | --------------------------------- |
| Simple to implement          | Yes                        | Slightly more complex             |
| Jump directly to page 100    | Easy                       | Not naturally                     |
| Large datasets               | Can become slow            | Usually more efficient            |
| New rows between pages       | Can cause duplicates/skips | More stable for forward traversal |
| Requires cursor              | No                         | Yes                               |
| Requires deterministic order | Yes                        | Yes                               |
| Good for infinite scrolling  | Less ideal                 | Excellent                         |

Keyset pagination is not a complete snapshot guarantee. Updates to sort keys, deletions and concurrent changes can still affect what the user sees. If you need a consistent snapshot across multiple page requests, you need a separate consistency strategy.

### **When to use which?**

- Admin dashboards with direct page navigation: OFFSET can be convenient.
- Product feeds: Keyset pagination is often better.
- Large order histories: Keyset pagination is often better.
- Infinite scrolling: Keyset pagination is usually a good fit.

# **5.5 Partitioning, materialized views and production profiling**

Now imagine a payments application with 500 million transaction records.

Even with good indexes, maintaining and querying such a large table can become challenging.

We can use techniques such as partitioning, materialized views and query profiling.

## **1. What is partitioning?**

Partitioning means splitting one large logical table into smaller physical pieces called partitions.

To the application, it can still look like one table.

For example, instead of storing every transaction in one physical table, we can divide transactions by year or month.

[SQL Series 9: PostgreSQL Partitioning — Scaling to Billions of Rows Without Downtime | by Mayurkumar Surani | Mar, 2026 | Medium](https://images.openai.com/static-rsc-4/uHaTp5R4ESACg8ZHBGF312M5rDLcUWiSGJd-yUUvvUaitpIaT0Gv8V6iel0CAngdH1fYrgleTWH8bGwnnU__ZtM_UwnTJffM5ByHtU7fh9ySM491O82deZKjas8KgKSF-GJb8VfGWiantuLeQ_HuiS3KrSF5BA3Xbn5QiC9jpQM?purpose=inline)

[mayursurani.medium.com](https://mayursurani.medium.com/sql-series-9-postgresql-partitioning-scaling-to-billions-of-rows-without-downtime-1f528690fcc1?utm_source=chatgpt.com)

### **Range partitioning**

Rows are divided according to ranges of values.

Example: Transactions partitioned by month.

```
CREATE TABLE transactions (
    transaction_id BIGINT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    created_at DATE NOT NULL
)
PARTITION BY RANGE (created_at);
```

Create partitions:

```
CREATE TABLE transactions_2026_01
PARTITION OF transactions
FOR VALUES FROM ('2026-01-01') TO ('2026-02-01');

CREATE TABLE transactions_2026_02
PARTITION OF transactions
FOR VALUES FROM ('2026-02-01') TO ('2026-03-01');

CREATE TABLE transactions_2026_03
PARTITION OF transactions
FOR VALUES FROM ('2026-03-01') TO ('2026-04-01');
```

Now insert through the parent table:

```
INSERT INTO transactions
VALUES (1, 500, '2026-01-15');
```

PostgreSQL automatically routes the row to the January partition.

Query:

```
SELECT *
FROM transactions
WHERE created_at >= DATE '2026-01-01'
  AND created_at < DATE '2026-02-01';
```

PostgreSQL can identify that only the January partition is needed.

This is called **partition pruning**.

### **Why is partition pruning useful?**

Without pruning, PostgreSQL might need to inspect many partitions.

With pruning, it can eliminate partitions that cannot contain matching rows.

For example:

```
SELECT *
FROM transactions
WHERE created_at >= DATE '2026-02-01'
  AND created_at < DATE '2026-03-01';
```

Only the February partition is relevant.

**Important:** Partitioning does not automatically make every query faster. Queries that need data from all partitions may not benefit much.

## **2. List partitioning**

List partitioning divides rows according to specific values.

Example: Separate orders by region.

```
CREATE TABLE regional_orders (
    order_id BIGINT NOT NULL,
    region TEXT NOT NULL,
    amount NUMERIC(12, 2)
)
PARTITION BY LIST (region);
```

Create partitions:

```
CREATE TABLE orders_india
PARTITION OF regional_orders
FOR VALUES IN ('INDIA');

CREATE TABLE orders_us
PARTITION OF regional_orders
FOR VALUES IN ('USA');

CREATE TABLE orders_uk
PARTITION OF regional_orders
FOR VALUES IN ('UK');
```

Query:

```
SELECT *
FROM regional_orders
WHERE region = 'INDIA';
```

PostgreSQL can prune unrelated region partitions.

## **3. Hash partitioning**

Hash partitioning distributes rows using a hash of the partition key.

Example:

```
CREATE TABLE user_events (
    event_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    event_data JSONB
)
PARTITION BY HASH (user_id);
```

Create four partitions:

```
CREATE TABLE user_events_0
PARTITION OF user_events
FOR VALUES WITH (MODULUS 4, REMAINDER 0);

CREATE TABLE user_events_1
PARTITION OF user_events
FOR VALUES WITH (MODULUS 4, REMAINDER 1);

CREATE TABLE user_events_2
PARTITION OF user_events
FOR VALUES WITH (MODULUS 4, REMAINDER 2);

CREATE TABLE user_events_3
PARTITION OF user_events
FOR VALUES WITH (MODULUS 4, REMAINDER 3);
```

PostgreSQL calculates the hash of `user_id` and sends the row to the corresponding partition.

This can distribute data across partitions, but it does not automatically improve every query.

## **4. Vertical partitioning**

Vertical partitioning means separating columns rather than rows.

Imagine a users table:

```
users
-----
user_id
name
email
phone
profile_description
profile_image
large_metadata
```

Most application queries need only:

```
user_id
name
email
```

We could separate the less frequently accessed data:

```
CREATE TABLE users (
    user_id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE
);

CREATE TABLE user_profiles (
    user_id BIGINT PRIMARY KEY REFERENCES users(user_id),
    profile_description TEXT,
    profile_image TEXT,
    large_metadata JSONB
);
```

Now basic user queries do not need to read the profile data.

This is vertical partitioning at the schema-design level.

It can reduce the amount of data accessed for common queries, but it introduces joins when both sets of columns are needed.

## **5. Partitioning versus indexing**

This is a common interview question.

| Indexing                                | Partitioning                                               |
| --------------------------------------- | ---------------------------------------------------------- |
| Creates a data structure to locate rows | Splits a logical table into smaller physical tables        |
| Helps find matching rows                | Helps eliminate irrelevant partitions                      |
| Usually applies to a table or partition | Organizes a large table by a partition key                 |
| Useful for selective lookups            | Useful for very large tables with suitable access patterns |

They are not replacements for each other.

You can create indexes on partitions too.

**Example:** A transaction table can be partitioned by month and each partition can have an index on `customer_id`.

## **6. Standard views**

A view is a saved SQL query.

Example:

```
CREATE VIEW active_users AS
SELECT *
FROM users
WHERE status = 'ACTIVE';
```

Now:

```
SELECT *
FROM active_users;
```

PostgreSQL executes the underlying query when the view is referenced.

A standard view generally does not store a separate copy of the query result.

Advantages:

- Reuse common queries.
- Hide query complexity.
- Provide a convenient interface to data.
- Help control which columns are exposed.

## **7. Materialized views**

A materialized view stores the result of a query.

Imagine calculating monthly revenue repeatedly from millions of order records.

Instead of recalculating it for every dashboard request, we can store the result.

```
CREATE MATERIALIZED VIEW monthly_revenue AS
SELECT
    DATE_TRUNC('month', created_at) AS month,
    SUM(total_amount) AS revenue
FROM orders
WHERE status = 'PAID'
GROUP BY DATE_TRUNC('month', created_at);
```

Query it:

```
SELECT *
FROM monthly_revenue
ORDER BY month;
```

The result is stored, so reading it can be much faster than running the original aggregation every time.

### **Refresh a materialized view**

The underlying orders may change. We need to refresh the stored result:

```
REFRESH MATERIALIZED VIEW monthly_revenue;
```

This recomputes and updates the materialized view.

### **Concurrent refresh**

PostgreSQL also supports:

```
REFRESH MATERIALIZED VIEW CONCURRENTLY monthly_revenue;
```

This allows concurrent readers to continue accessing the materialized view while the refresh takes place.

There is an important requirement: the materialized view needs a suitable unique index that covers all rows and uses only column names, not expressions or partial-index conditions.

For example:

```
CREATE UNIQUE INDEX idx_monthly_revenue_month
ON monthly_revenue(month);
```

Now concurrent refresh can be used.

It still takes resources and may take longer than a normal refresh.

### **Standard view versus materialized view**

| Standard view                                 | Materialized view                   |
| --------------------------------------------- | ----------------------------------- |
| Stores the query definition                   | Stores query results                |
| Reads underlying tables                       | Reads stored results                |
| Reflects current underlying data when queried | Can become stale                    |
| Usually no refresh needed                     | Needs refresh                       |
| Good for simplifying queries                  | Good for expensive repeated reports |

**Remember:** A materialized view trades freshness and storage for faster reads.

## **8. Production profiling with pg_stat_statements**

Now imagine your application has 1,000 SQL queries.

Which query should you optimize first?

You should not randomly add indexes.

First identify which queries consume the most resources.

PostgreSQL provides the `pg_stat_statements` extension.

Enable it in the server configuration where required, then create the extension in your database:

```
CREATE EXTENSION IF NOT EXISTS pg_stat_statements;
```

You can inspect frequently executed queries:

```
SELECT
    query,
    calls,
    total_exec_time,
    mean_exec_time,
    rows
FROM pg_stat_statements
ORDER BY total_exec_time DESC
LIMIT 10;
```

Meaning:

| Column            | Meaning                                      |
| ----------------- | -------------------------------------------- |
| `query`           | Normalized query text                        |
| `calls`           | Number of executions                         |
| `total_exec_time` | Total execution time across calls            |
| `mean_exec_time`  | Average execution time                       |
| `rows`            | Total rows returned or affected, as reported |

You can also find queries with high average execution time:

```
SELECT
    query,
    calls,
    mean_exec_time,
    total_exec_time
FROM pg_stat_statements
ORDER BY mean_exec_time DESC
LIMIT 10;
```

Why examine both?

- A query that takes 10 ms but runs 1 million times can consume substantial total time.
- A query that takes 5 seconds but runs once may be a different kind of problem.

## **9. A practical production profiling workflow**

Use this process:

1. **Identify slow or expensive queries**

   Use application monitoring and `pg_stat_statements`.
2. **Inspect the execution plan**

   Use `EXPLAIN (ANALYZE, BUFFERS)`.
3. **Find the problem**

   Check scans, row estimates, joins, sorts, loops and buffer activity.
4. **Make a targeted change**

   Rewrite the query, update statistics, or add an appropriate index.
5. **Measure again**

   Compare execution time, buffers and actual rows.

The important point is that optimization should be based on evidence.

Don't add an index just because a query looks complicated.

# **Part 5 problem-solving questions — worked solutions**

Now let's solve all ten questions from your syllabus.

## **Problem 1. Why is a query using an index slower than a sequential scan?**

Suppose:

```
SELECT *
FROM employees
WHERE department_id = 10;
```

An index exists on `department_id`.

But suppose department 10 contains 80% of all employees.

Using the index may require:

- Reading many index entries.
- Visiting many heap pages.
- Performing many heap lookups.

A sequential scan may read the table more efficiently.

**Answer:** An index scan is not always faster. If a query returns a large percentage of the table, a sequential scan can have a lower estimated cost.

## **Problem 2. Design a composite index for customer, status and date**

Query:

```
SELECT *
FROM orders
WHERE customer_id = 101
  AND status = 'PAID'
  AND created_at >= DATE '2026-01-01'
ORDER BY created_at DESC;
```

Possible index:

```
CREATE INDEX idx_orders_customer_status_date
ON orders (
    customer_id,
    status,
    created_at DESC
);
```

Reason:

- `customer_id` equality filter.
- `status` equality filter.
- `created_at` range and ordering.

## **Problem 3. Explain an EXPLAIN ANALYZE plan**

Example:

```
Index Scan using idx_orders_customer on orders
  (cost=0.42..15.50 rows=5 width=50)
  (actual time=0.020..0.080 rows=7 loops=1)
  Index Cond: (customer_id = 101)
Planning Time: 0.200 ms
Execution Time: 0.100 ms
```

Interpretation:

- PostgreSQL chose an Index Scan.
- It expected 5 rows.
- It actually returned 7.
- The scan ran once.
- Execution time was approximately 0.1 ms in this example.

## **Problem 4. Identify a non-SARGable query and rewrite it**

Original:

```
SELECT *
FROM orders
WHERE EXTRACT(YEAR FROM created_at) = 2026;
```

Rewrite:

```
SELECT *
FROM orders
WHERE created_at >= DATE '2026-01-01'
  AND created_at < DATE '2027-01-01';
```

Reason: Direct range comparisons can use a normal index on `created_at`.

## **Problem 5. Compare nested-loop, hash and merge joins**

- Nested Loop: Iterates through one input and finds matching rows in the other.
- Hash Join: Builds a hash table and probes it for matches.
- Merge Join: Matches two sorted inputs.

PostgreSQL chooses according to estimated cost and available data structures.

## **Problem 6. Explain why a query spills to disk during sorting**

Example:

```
Sort Method: external merge
Disk: 120000kB
```

The sort needed more memory than was available for that operation, so PostgreSQL used temporary disk files.

Possible improvements:

- Reduce the number of rows before sorting.
- Avoid unnecessary columns or sorting.
- Add a suitable index that supports the required order.
- Adjust `work_mem` carefully after measuring.

## **Problem 7. Optimize a query with a large OFFSET**

Original:

```
SELECT *
FROM orders
ORDER BY order_id
LIMIT 20 OFFSET 1000000;
```

Use keyset pagination:

```
SELECT *
FROM orders
WHERE order_id > 1000000
ORDER BY order_id
LIMIT 20;
```

This is appropriate if `1000000` is the last ID from the previous page, not merely an assumed page number.

Create or use an index on `order_id`.

## **Problem 8. Design an index for a leaderboard**

Query:

```
SELECT user_id, score
FROM user_scores
WHERE competition_id = 10
ORDER BY score DESC, user_id
LIMIT 10;
```

Index:

```
CREATE INDEX idx_leaderboard
ON user_scores(competition_id, score DESC, user_id);
```

Reason:

- Filter by competition.
- Order by descending score.
- Use user ID as a deterministic tie-breaker.

## **Problem 9. Explain when an index-only scan still performs heap fetches**

An index-only scan can return the requested columns from the index, but PostgreSQL must also establish that the corresponding tuple version is visible.

The Visibility Map tells PostgreSQL whether a heap page is all-visible.

If the page is not all-visible, PostgreSQL may visit the heap to check visibility.

Therefore:

```
Index Only Scan
Heap Fetches: 100
```

is possible.

## **Problem 10. Design a partitioning strategy for a large transaction table**

Suppose we have 500 million transactions and most application queries filter by transaction date.

A reasonable starting strategy is monthly range partitioning.

```
CREATE TABLE transactions (
    transaction_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    created_at DATE NOT NULL
)
PARTITION BY RANGE (created_at);
```

Create monthly partitions.

Then create an appropriate index on each partition, such as:

```
CREATE INDEX idx_transactions_customer
ON transactions_2026_01(customer_id);
```

Benefits:

- Queries filtering by date can use partition pruning.
- Old data can be archived or removed by partition operations.
- Maintenance can be performed partition by partition.

One important PostgreSQL detail: a primary key or unique constraint on a partitioned table generally must include all partition-key columns. This affects how you design transaction IDs and uniqueness.

# **Part 5 practical exercises**

Try these in PostgreSQL. These exercises will help you understand the concepts rather than just memorize them.

**Part 5 exercise tracker**

0/14

Create an index on orders.created_at and compare a YEAR/EXTRACT filter with a date-range filter.

Create an expression index on LOWER(email) and test a case-insensitive lookup.

Enable pg_trgm and create a GIN trigram index for substring searches.

Create a composite index on (customer_id, status, created_at).

Create a covering index using INCLUDE and inspect whether PostgreSQL chooses an Index Only Scan.

Create a partial index for pending orders.

Run EXPLAIN on a query before and after creating an index.

Run EXPLAIN (ANALYZE, BUFFERS) and compare estimated rows with actual rows.

Compare a Sequential Scan, Index Scan and Bitmap Heap Scan using different filters.

Create a join between employees and departments and inspect its join algorithm.

Try OFFSET pagination and then implement keyset pagination.

Create a range-partitioned transactions table and test partition pruning.

Create a materialized view for monthly revenue and refresh it.

Enable pg_stat_statements and inspect expensive queries.

Reset exercises

# **Part 5 — interview revision sheet**

These are the concepts you should be able to explain without looking at your notes.

| Concept              | Remember                                             |
| -------------------- | ---------------------------------------------------- |
| SARGable             | Write predicates that allow efficient index searches |
| Expression index     | Index the result of an expression                    |
| `pg_trgm`            | Supports substring and similarity searches           |
| Composite index      | Index multiple columns in a particular order         |
| Leftmost prefix      | Leading columns generally matter most                |
| Covering index       | Contains all values needed by a query                |
| `INCLUDE`            | Stores extra values in a PostgreSQL index            |
| Index-only scan      | Can avoid heap visits when visibility permits        |
| Partial index        | Indexes only rows matching a condition               |
| Selectivity          | How much a condition narrows down the data           |
| `EXPLAIN`            | Shows the estimated execution plan                   |
| `EXPLAIN ANALYZE`    | Executes and measures the query                      |
| Sequential Scan      | Reads table pages sequentially                       |
| Index Scan           | Uses an index and may visit heap tuples              |
| Bitmap Scan          | Collects tuple locations before visiting heap pages  |
| Hash Join            | Builds and probes a hash table                       |
| Nested Loop          | Finds matches for each outer row                     |
| Merge Join           | Matches sorted inputs                                |
| Keyset pagination    | Uses the last row's key as the next-page cursor      |
| Partition pruning    | Avoids irrelevant partitions                         |
| Materialized view    | Stores the result of a query                         |
| `pg_stat_statements` | Tracks query execution statistics                    |

## **Important mistakes to avoid**

1. Assuming every index makes a query faster.
2. Creating too many indexes.
3. Assuming a composite index works equally well for every column independently.
4. Assuming `EXPLAIN` and `EXPLAIN ANALYZE` are the same.
5. Treating estimated cost as execution time.
6. Assuming an Index Only Scan always avoids heap fetches.
7. Increasing `work_mem` globally without considering concurrency.
8. Assuming Hash Join is always better than Nested Loop.
9. Using a non-unique cursor for pagination.
10. Assuming partitioning automatically improves every query.
11. Assuming a materialized view always contains fresh data.
12. Optimizing queries without first measuring their performance.

# **Part 5 completion checklist**

**You should now be comfortable with:**

- SARGable predicates and index-friendly SQL.
- Function-based filters and expression indexes.
- Leading wildcard searches and `pg_trgm`.
- Full-text search.
- Composite and covering indexes.
- Leftmost-prefix principle and PostgreSQL skip scan.
- Partial indexes and `INCLUDE`.
- Selectivity and index write overhead.
- `CREATE INDEX CONCURRENTLY`.
- `EXPLAIN`, `EXPLAIN ANALYZE` and `BUFFERS`.
- Sequential, index, bitmap and index-only scans.
- Statistics, loops and disk spills.
- Nested Loop, Hash and Merge Joins.
- OFFSET and keyset pagination.
- Range, list and hash partitioning.
- Vertical partitioning.
- Standard and materialized views.
- `pg_stat_statements` and query profiling.

# **What's next?**

**SQL Part 6 of 6**

Final part

# **SQL in Java, Spring Boot, JPA and Hibernate**

The final part connects your SQL knowledge to real backend development.

Topics include:

1. JDBC and PreparedStatement.
2. Connecting Java applications to PostgreSQL.
3. Spring Boot database integration.
4. Spring Data JPA and Hibernate.
5. Entity relationships and mappings.
6. JPQL versus native SQL.
7. Transactions with `@Transactional`.
8. N+1 query problem and fetch strategies.
9. Pagination and sorting in Spring Data.
10. Bulk operations, connection pooling and production best practices.

**My recommendation:** Before Part 6, practise reading `EXPLAIN ANALYZE` and designing composite indexes. These two skills will help you move beyond simply writing SQL that works to writing SQL that performs well in production.