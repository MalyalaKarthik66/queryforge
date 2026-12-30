I've now been able to open and inspect both uploaded Markdown files:

1. Your **DBMS notes** (`DBMS 42603...md`): 2,587 lines.
2. **Gemini's two responses** (`gemini_responses.md`): 675 lines, including its original six-part SQL syllabus, five additions, SQL interview question bank, 26 LeetCode problem references and DBMS question bank.

I used both as the basis for this plan. In particular, I'm retaining Gemini's six-part structure, adding its five later recommendations in the correct places, and aligning the final part with your decision to prioritize **Java + Spring Boot**.&#x20;

gemini_responses.md

gemini_responses.md



One distinction about the company labels: the names in brackets below are the companies attributed to questions in the supplied research document. Treat them as reported interview examples, not a guarantee that every company asks that exact question in every hiring cycle.

# **SQL Master Preparation Syllabus**

Primary dialect: PostgreSQL

**Target:** SDE-1, SDE-2 and relevant SDE-3 SQL interviews

**Structure:** 6 learning responses

**Learning emphasis:** Query writing and problem solving first; production SQL, performance and Java backend integration afterward.

**Scope:** Focus on practical SQL used in software engineering. No unrelated DBA, BI or data-warehouse syllabus.

## **How the six responses fit together**

1. **SQL foundations, filtering and NULL logic**

   Learn SQL syntax, command families, evaluation order, filtering, dates and NULL traps.
2. **Joins, aggregation, subqueries and CTEs**

   Learn how to combine tables and solve multi-table business queries.
3. **Window functions and advanced SQL problem solving**

   Learn ranking, running totals, gaps and islands, sessionization and analytical patterns.
4. **Transactional SQL, concurrency and schema design**

   Learn safe writes, upserts, row locking, booking/payment queries and MySQL differences.
5. **SQL performance, indexing and query optimization**

   Learn execution plans, index design, joins internally, pagination and production performance.
6. **SQL in Java, Spring Boot, JPA and Hibernate**

   Learn how SQL behaves inside real Java backend applications, including ORM pitfalls, transactions and connection pools.

# **Part 1 — SQL Foundations, Filtering, Clause Evaluation and NULL Logic**

Essential foundation

**Objective:** Be able to write correct SQL queries from scratch and understand exactly how PostgreSQL evaluates them.

### **Topic 1.1 — SQL command families and logical query evaluation**

Learn:

- SQL versus PostgreSQL: SQL is the query language; PostgreSQL is the database management system that executes it.
- DDL: `CREATE`, `ALTER`, `DROP`, `TRUNCATE`.
- DML: `INSERT`, `UPDATE`, `DELETE`.
- DQL: `SELECT`.
- DCL: `GRANT`, `REVOKE`.
- TCL: `COMMIT`, `ROLLBACK`, `SAVEPOINT`.
- Basic table creation, inserting rows, updating records and deleting records.
- Logical query evaluation order:

`FROM/JOIN → WHERE → GROUP BY → HAVING → SELECT → DISTINCT → ORDER BY → LIMIT/OFFSET`

- Why `WHERE` cannot directly reference a `SELECT` alias, aggregate result or window-function result.
- Difference between logical evaluation order and the physical execution plan chosen by PostgreSQL.

### **Topic 1.2 — Filtering, conditions, data types, dates and strings**

Learn:

- Comparison operators: `=`, `!=`, `<>`, `>`, `<`, `>=`, `<=`.
- Logical operators: `AND`, `OR`, `NOT`.
- `BETWEEN`, `IN`, `NOT IN`, `LIKE`, `ILIKE`.
- Pattern matching with `%` and `_`.
- Conditional expressions: `CASE WHEN`, `THEN`, `ELSE`, `END`.
- `COALESCE()`, `NULLIF()`.
- String functions: `LOWER()`, `UPPER()`, `LENGTH()`, `TRIM()`, `SUBSTRING()`, `CONCAT()`.
- Numeric functions: `ROUND()`, `FLOOR()`, `CEIL()`, `ABS()`.
- Type conversion: `CAST()` and PostgreSQL `::`.
- Integer division versus decimal division; calculating percentages and ratios correctly.
- Date and timestamp types, date comparison and date extraction.
- `EXTRACT()`, `DATE_TRUNC()`, `MAKE_DATE()`, `TO_CHAR()`.
- Interval arithmetic and `EXTRACT(EPOCH FROM ...)`.
- `AT TIME ZONE` and UTC/IST timestamp normalization.
- `JUSTIFY_HOURS()` and `DATE_PART()` for duration calculations.
- Range bucketing with `CASE WHEN`, such as score ranges `0–200`, `201–400`.

*Reported question examples: TikTok and Snapchat (integer division/activation rates); JPMorgan (date construction); Bloomberg (date formatting); Amazon (duration conversion); Intuit (range bucketing).*

### **Topic 1.3 — NULL values and three-valued logic**

Learn:

- What `NULL` means and why it is different from zero and an empty string.
- SQL's `TRUE`, `FALSE` and `UNKNOWN`.
- Why `NULL = NULL`, `column = NULL` and `column != NULL` do not behave as ordinary comparisons.
- `IS NULL` and `IS NOT NULL`.
- `IS DISTINCT FROM` in PostgreSQL.
- PostgreSQL NULL-safe comparisons versus MySQL `<=>`.
- How `COUNT(*)`, `COUNT(column)`, `SUM()` and `AVG()` handle NULLs.
- How `GROUP BY` groups NULL values.
- How `UNIQUE` constraints treat NULL values in PostgreSQL.
- The `NOT IN` + NULL trap.
- Why `NOT EXISTS` is often safer than `NOT IN`.

*Reported question examples: Oracle (tree-node NULL classification); TikTok (NULL handling in activation queries); LinkedIn (filtering and aggregation).*

**Part 1 problem-solving questions**

1. Find employees whose salary is between two values.
2. Find users who have not provided an email address.
3. Calculate the percentage of successful transactions.
4. Categorize users into age or score ranges.
5. Find records created in a particular month.
6. Find the duration between two events.
7. Find users who have no matching record in another table.
8. Explain why a `NOT IN` query returns no rows when its subquery contains NULL.

# **Part 2 — Joins, Aggregation, Set Operations, Subqueries and CTEs**

Very high interview importance

**Objective:** Given multiple related tables, independently derive the query that produces the required output.

### **Topic 2.1 — Joins and anti-join patterns**

**Subtopic 2.1.1 — Standard joins**

- `INNER JOIN`.
- `LEFT JOIN`.
- `RIGHT JOIN`.
- `FULL OUTER JOIN`.
- `CROSS JOIN`.
- Cartesian product and output row-count reasoning.
- Joining two, three or more tables.
- Join conditions using primary and foreign keys.

**Subtopic 2.1.2 — Self-joins and anti-joins**

- What a self-join is and when it is needed.
- Employee-to-manager relationships.
- Comparing rows from the same table.
- Finding users who never placed an order.
- Finding products that have never been purchased.
- `LEFT JOIN ... WHERE right.id IS NULL`.
- `NOT EXISTS` and correlated anti-join patterns.
- Ordered self-joins for unique combinations and consecutive-day comparisons.

**Subtopic 2.1.3 — The&#x20;**`ON`**&#x20;versus&#x20;**`WHERE`**&#x20;trap**

- Difference between conditions in `ON` and `WHERE`.
- Why filtering a right-side table in `WHERE` can turn a `LEFT JOIN` into an effective inner join.
- Preserving unmatched rows.
- `COUNT(*)` versus `COUNT(right_table.id)` after a left join.
- Avoiding accidental row multiplication in multi-table joins.

*Reported question examples: Oracle (outer joins and subqueries); Accenture (three-table joins); BNY (joins and complexity); Amazon and McKinsey (ordered multi-way self-joins).*

### **Topic 2.2 — Grouping, aggregation and relational division**

Learn:

- Aggregate functions: `COUNT()`, `SUM()`, `AVG()`, `MIN()`, `MAX()`.
- `GROUP BY` with one or multiple columns.
- `WHERE` versus `HAVING`.
- Filtering aggregated results.
- Conditional aggregation with `SUM(CASE WHEN ...)`.
- PostgreSQL aggregate `FILTER (WHERE ...)`.
- Counting distinct values.
- Computing ratios, rates, percentages and averages.
- `ONLY_FULL_GROUP_BY` behavior in MySQL.
- Functional dependency and grouped-query correctness.
- Relational division: finding customers who purchased every required product/category.

*Reported question examples: Visa (male/female counts in one query); Intuit (CTR by score range); Microsoft (customers buying from every category); LinkedIn (skills matching a set).*

### **Topic 2.3 — Set operations**

Learn:

- `UNION`.
- `UNION ALL`.
- `INTERSECT`.
- `EXCEPT`.
- Duplicate elimination.
- Column count, type and ordering requirements.
- When `UNION ALL` is preferable to `UNION`.
- How to combine query results from different tables.

*Reported question examples: Oracle (counting results from a UNION of joins).*

### **Topic 2.4 — Subqueries and CTEs**

Learn:

- What a subquery is.
- Non-correlated subqueries.
- Correlated subqueries.
- Scalar subqueries.
- Multi-row and multi-column subqueries.
- `IN`, `EXISTS`, `NOT EXISTS`.
- `ANY`, `ALL`.
- `EXISTS` versus `IN`.
- Subqueries in `SELECT`, `FROM` and `WHERE`.
- Common Table Expressions using `WITH`.
- Multiple chained CTEs.
- CTEs versus subqueries.
- PostgreSQL CTE inlining and `MATERIALIZED`.
- When a temporary table and index are more appropriate.
- Tie-safe maximum queries using `= (SELECT MAX(...))` instead of arbitrarily selecting one row.
- Tree node classification: `Root`, `Inner` and `Leaf`.

*Reported question examples: Adobe (maximum funding with ties); Oracle (tree classification); ChargeBee (restricted seventh-highest salary problem).*

**Part 2 problem-solving questions**

1. Find employees and their manager names.
2. Find users who never made a purchase.
3. Find departments with more than five employees.
4. Find the average salary in each department.
5. Find customers who bought every product in a category.
6. Find the maximum-funded projects in each village, retaining ties.
7. Classify tree nodes as root, inner or leaf.
8. Find the seventh-highest salary without using `LIMIT`, `RANK`, CTEs or subqueries.
9. Join three normalized tables to produce a business report.
10. Explain why a `LEFT JOIN` unexpectedly behaves like an `INNER JOIN`.

# **Part 3 — Window Functions and Advanced SQL Problem Solving**

Critical for medium and hard SQL questions

**Objective:** Become comfortable solving multi-step SQL problems involving ranking, event histories, time series, consecutive records and running calculations.

### **Topic 3.1 — Window-function fundamentals and frame clauses**

Learn:

- What window functions are.
- Difference between `GROUP BY` and window functions.
- `OVER()`.
- `PARTITION BY`.
- `ORDER BY` inside a window.
- Window frames.
- `ROWS` versus `RANGE`.
- Default frame behavior when `ORDER BY` is present.
- `UNBOUNDED PRECEDING`, `CURRENT ROW`, `UNBOUNDED FOLLOWING`.
- Why tied ordering values can affect running calculations.
- Why `LAST_VALUE()` can return the current row unless the frame is explicitly extended.

### **Topic 3.2 — Ranking, top-N per group and deduplication**

Learn:

- `ROW_NUMBER()`.
- `RANK()`.
- `DENSE_RANK()`.
- `NTILE()`.
- Exact difference between their tie-handling behavior.
- Second-highest and Nth-highest salary.
- Top N employees per department.
- Top N products per category.
- Latest record per user/entity.
- Duplicate-record removal using `ROW_NUMBER()`.
- Deterministic ordering using a unique tie-breaker.
- PostgreSQL `DISTINCT ON`.
- Deduplication at scale and why ordering matters.

*Reported question examples: Infosys SP/DSE (top salaries by department); Walmart SDE-II (latest entry per user); ChargeBee (seventh-highest salary); Uber (third transaction per user).*

### **Topic 3.3 — Offset and boundary window functions**

Learn:

- `LAG()`.
- `LEAD()`.
- `FIRST_VALUE()`.
- `LAST_VALUE()`.
- `NTH_VALUE()` where relevant.
- Previous and next row comparison.
- Day-over-day changes.
- Time gaps between events.
- Detecting consecutive identical values.
- Detecting changes in user status or transaction state.

*Reported question examples: Amazon (server utilization start/stop events); Stripe (repeated payments); JPMorgan (first month of card launch); Bloomberg (monthly stock-price extremes).*

### **Topic 3.4 — Advanced SQL interview patterns**

**Subtopic 3.4.1 — Running totals and moving averages**

- Running `SUM()` and `AVG()`.
- Explicit `ROWS BETWEEN` frames.
- Seven-day moving averages.
- Cumulative transaction balances.
- Signed debit/credit transformations before applying window functions.

*Reported question examples: Twitter/X (rolling averages); PayPal (final account balance); Amazon (cumulative allocation).*

**Subtopic 3.4.2 — Gaps and islands**

- Meaning of gaps and islands.
- Consecutive dates and consecutive IDs.
- Deduplicating same-day events before grouping.
- `ROW_NUMBER()`-based grouping keys.
- Longest consecutive streak.
- Handling single-day islands, duplicates and boundary rows.

*Reported question examples: Amazon (shopping spree across consecutive days); Intuit (consecutive filing years); LeetCode 601 (consecutive stadium visits).*

**Subtopic 3.4.3 — Event sessionization**

- What a user session means.
- Detecting gaps greater than a specified time interval.
- `LAG()` to compare adjacent events.
- Creating a new-session flag with `CASE`.
- Cumulative `SUM()` to assign session IDs.
- Calculating session duration and event counts.

*Reported question examples: PhonePe (rolling transaction windows); Stripe (transactions within a ten-minute interval).*

**Subtopic 3.4.4 — Missing dates and calendar spine**

- Generate a complete date range using PostgreSQL `generate_series()`.
- `LEFT JOIN` actual activity to the date range.
- Detect missing dates.
- Fill missing periods with zero counts.
- Monthly and daily reporting.

*Reported question examples: Amazon and JPMorgan (date-based activity/reporting patterns).*

**Subtopic 3.4.5 — Recursive CTEs**

- `WITH RECURSIVE`.
- Anchor query.
- Recursive member.
- `UNION ALL`.
- Hierarchical organization charts.
- Category trees and dependency graphs.
- Depth limits and cycle prevention.

*Reported question examples: Oracle (tree classification); Google (senior-manager hierarchy).*

**Subtopic 3.4.6 — Advanced analytical query patterns**

- Median using `PERCENTILE_CONT(0.5)`.
- Median from a frequency table.
- Retention and next-day activity.
- Consecutive purchase and activity patterns.
- Greedy/cumulative capacity allocation using running `SUM()` and `FLOOR()`.
- Tie-safe rankings and multi-level maximums.

*Reported question examples: Google (median search frequency); Amazon (warehouse inventory capacity); Meta (active-user retention); Wayfair (year-on-year growth); LeetCode 569 (median employee salary).*

**Part 3 problem-solving questions**

1. Find the second-highest salary in each department.
2. Find the top three salaries per department.
3. Find each user's latest transaction.
4. Find the third transaction for every user.
5. Find users active for three consecutive days.
6. Calculate a seven-day moving average.
7. Find the longest consecutive login streak.
8. Identify duplicate payments within ten minutes.
9. Calculate next-day user retention.
10. Generate missing dates in an activity table.
11. Find the median salary.
12. Calculate each user's session boundaries.
13. Find the maximum cumulative allocation that fits within a capacity.

# **Part 4 — Transactional SQL, Concurrency, Schema Design and MySQL Differences**

Important for backend engineering

**Objective:** Write SQL that is safe when multiple application requests execute simultaneously, and design tables and queries for real product requirements.

### **Topic 4.1 — Atomic upserts, DML returning and safe bulk operations**

Learn:

- `INSERT`.
- `UPDATE`.
- `DELETE`.
- `TRUNCATE`.
- `DROP`.
- Difference between `DELETE`, `TRUNCATE` and `DROP`.
- PostgreSQL `INSERT ... ON CONFLICT`.
- `ON CONFLICT DO NOTHING`.
- `ON CONFLICT DO UPDATE`.
- `RETURNING`.
- Atomic upserts and why application-level check-then-insert can create race conditions.
- Idempotent writes using unique constraints and idempotency keys.
- MySQL `INSERT ... ON DUPLICATE KEY UPDATE`.
- Bulk inserts and updates.
- Batched deletes for large tables.
- Transaction boundaries and rollback behavior.

*Reported question examples: Razorpay (idempotent payment handling); PayPal (ledger balance); PostgreSQL backend interviews (atomic upserts).*

### **Topic 4.2 — Row-level locking and SQL concurrency patterns**

Learn:

- Why concurrent requests create race conditions.
- `SELECT ... FOR UPDATE`.
- `SELECT ... FOR SHARE`.
- Row-level locks.
- Lock waiting and transaction boundaries.
- `NOWAIT`.
- `SKIP LOCKED`.
- Preventing double booking and double spending.
- Database-backed job queues with multiple workers.
- Ticket/seat allocation and inventory reservations.
- Deadlock scenarios.
- Acquiring locks in a consistent order.
- Keeping transactions short.
- Why external HTTP calls should not be made while holding database locks.
- How PostgreSQL isolation levels and locks interact.

*Reported question examples: Microsoft SDE-2 (concurrent booking); Razorpay (wallet/payment concurrency); Wayfair (booking/availability); PostgreSQL backend interviews (locking and deadlocks).*

### **Topic 4.3 — Production schema design and feature-based SQL**

Learn to translate requirements into relational tables, constraints and queries.

**Subtopic 4.3.1 — Relational schema design**

- Identify entities and relationships.
- One-to-one, one-to-many and many-to-many relationships.
- Primary keys and foreign keys.
- `UNIQUE`, `NOT NULL` and `CHECK`.
- Appropriate data types.
- Composite primary keys and unique constraints.
- Referential actions: `CASCADE`, `RESTRICT`, `SET NULL`.
- Index selection based on expected query patterns.

**Subtopic 4.3.2 — Four production-style interview designs**

1\. **Rental and booking system**

- Available versus booked vehicles.
- Time-interval overlap detection.
- Preventing double booking.
- Overdue returns.

2\. **Multi-tenant SaaS**

- Organization/user/resource relationships.
- `org_id` scoping.
- Composite unique indexes.
- Preventing cross-tenant data access through query design.

3\. **Payment and double-entry ledger**

- Accounts and transactions.
- Debit and credit records.
- Idempotency keys.
- Preventing duplicate payments.
- Constraints such as non-negative balances.
- Atomic transaction updates.

4\. **Progress tracking, forms and leaderboards**

- Users, courses, modules and progress.
- Forms, questions and answers.
- Aggregated progress.
- Global and friends leaderboards.
- Composite indexing.

**Subtopic 4.3.3 — SQL versus NoSQL schema defence**

- Relational versus document data models.
- Transactions and consistency requirements.
- Complex joins and relational constraints.
- Vertical versus horizontal scaling.
- When PostgreSQL is suitable.
- When a document database may be suitable.
- Defend your database choice for payments, inventory, bookings and user-generated content.

*Reported question examples: Wayfair (rental availability); HashedIn (Google Forms schema); Khatabook (progress and leaderboards); Uber, Amazon, Walmart and Swiggy (relational versus NoSQL design discussions).*

### **Topic 4.4 — PostgreSQL versus MySQL InnoDB: practical SQL differences**

Learn only the differences likely to affect your query-writing and backend interviews:

1. PostgreSQL heap tables with separate indexes versus InnoDB clustered primary-key storage.
2. PostgreSQL `FULL OUTER JOIN` versus MySQL's need to emulate it.
3. PostgreSQL Repeatable Read snapshot behavior versus InnoDB gap and next-key locking behavior.
4. Identity columns and UUID generation versus MySQL `AUTO_INCREMENT`.
5. PostgreSQL `IS DISTINCT FROM` versus MySQL `<=>`.
6. PostgreSQL `INTERVAL` and `ILIKE` versus MySQL date and case-insensitive comparison approaches.
7. `LIMIT` and `OFFSET` syntax similarities and dialect-specific differences.

**Part 4 problem-solving questions**

1. Implement an idempotent payment insertion.
2. Prevent two users from booking the same seat.
3. Write a job-queue query using `FOR UPDATE SKIP LOCKED`.
4. Design a bike-rental database and query available vehicles.
5. Design a payment ledger with constraints.
6. Write a query to find overdue rentals.
7. Explain why `ON CONFLICT` is safer than a separate existence check followed by an insert.
8. Explain how to prevent a deadlock in a multi-row transfer.

# **Part 5 — SQL Performance, Indexing, Execution Plans and Pagination**

Advanced backend differentiator

**Objective:** Understand not only whether a query is correct, but also why it is fast or slow and how to improve it.

### **Topic 5.1 — SARGable predicates and index-friendly queries**

Learn:

- Meaning of SARGable (Search Argument Able).
- How PostgreSQL can use an index to locate matching rows.
- Functions applied to indexed columns.
- Leading wildcard searches.
- Arithmetic applied to indexed columns.
- Implicit type conversions.
- `OR` conditions across different columns.
- Rewriting queries to use index-friendly ranges.
- Expression indexes for expressions such as `LOWER(email)`.
- PostgreSQL `pg_trgm` and full-text search as appropriate alternatives for text searches.

Examples to understand:

- `YEAR(order_date) = 2026` versus a date range.
- `LOWER(email) = ...` versus an expression index.
- `LIKE '%text%'` and why a normal B-tree index may not help.

*Reported question examples: Myntra (large-scale deduplication and query efficiency); product/backend interviews (SARGability and index selection).*

### **Topic 5.2 — Composite, covering and partial indexes**

Learn:

- Composite indexes.
- Leftmost-prefix principle.
- Equality conditions before range conditions and sorting.
- Index column ordering.
- PostgreSQL B-tree skip scan concept.
- Covering indexes.
- `INCLUDE` columns.
- Index-only scans.
- Visibility Map's role in index-only scans.
- Partial indexes with `WHERE`.
- Expression indexes.
- Index selectivity and cardinality.
- Read performance versus write amplification.
- Storage overhead from excessive indexes.
- `CREATE INDEX CONCURRENTLY`.
- Choosing an index from an actual query pattern.

*Reported question examples: Khatabook (leaderboard composite indexes); Amazon, Oracle, Uber and Nutanix (indexing internals); product SDE-2/3 interviews (covering and composite indexes).*

### **Topic 5.3 — Reading EXPLAIN and understanding physical query plans**

**Subtopic 5.3.1 — Query-plan diagnostics**

Learn:

- `EXPLAIN`.
- `EXPLAIN ANALYZE`.
- `EXPLAIN (ANALYZE, BUFFERS)`.
- Estimated rows versus actual rows.
- Cost estimates.
- Execution time.
- Sequential Scan.
- Index Scan.
- Index Only Scan.
- Bitmap Index Scan and Bitmap Heap Scan.
- Heap fetches.
- Buffer hits and reads.
- `ANALYZE` and stale statistics.
- Understanding `loops`.
- External merge sort and disk spills.
- Why an index scan is not always faster than a sequential scan.
- Safe use of `EXPLAIN ANALYZE` for write queries, using a transaction and rollback where appropriate.

**Subtopic 5.3.2 — Physical join algorithms**

Learn:

- Nested Loop Join.
- Indexed Nested Loop Join.
- Hash Join.
- Merge Join.
- When PostgreSQL may choose each.
- Build and probe phases of a hash join.
- Hash spill to disk.
- Sorting requirements for merge joins.
- How indexes and input sizes affect join selection.

*Reported question examples: Myntra (external sorting); BNY (join complexity and indexing); Amazon, Oracle, Nutanix and Cisco (indexing and query execution).*

### **Topic 5.4 — Keyset pagination versus OFFSET pagination**

Learn:

- `LIMIT`.
- `OFFSET`.
- Why large offsets become expensive.
- Why offset pagination can skip or duplicate records when new rows are inserted.
- Cursor/keyset pagination.
- Composite cursor keys.
- Unique tie-breakers.
- Tuple comparisons in PostgreSQL.
- Matching composite indexes.
- Cursor pagination in backend APIs.
- Why keyset pagination does not support arbitrary direct page jumps as naturally as OFFSET.

*Reported question examples: product SDE-2/3 backend interviews; Spring Data scrolling and pagination patterns.*

### **Topic 5.5 — Partitioning, materialized views and production profiling**

Learn:

- Horizontal partitioning.
- Range partitioning.
- List partitioning.
- Hash partitioning.
- Partition pruning.
- Vertical partitioning concept.
- Partitioning versus indexing.
- Standard views.
- Materialized views.
- `REFRESH MATERIALIZED VIEW`.
- `REFRESH MATERIALIZED VIEW CONCURRENTLY`.
- `pg_stat_statements`.
- Identifying slow queries before adding indexes.
- Basic production query profiling.

*Reported question examples: product/backend SDE-2/3 interviews; PostgreSQL performance and database engineering rounds.*

**Part 5 problem-solving questions**

1. Why is a query using an index slower than a sequential scan?
2. Design a composite index for filtering by customer, status and date.
3. Explain an `EXPLAIN ANALYZE` plan.
4. Identify a non-SARGable query and rewrite it.
5. Compare nested-loop, hash and merge joins.
6. Explain why a query spills to disk during sorting.
7. Optimize a query with a large `OFFSET`.
8. Design an index for a leaderboard.
9. Explain when an index-only scan still performs heap fetches.
10. Design a partitioning strategy for a large transaction table.

# **Part 6 — SQL in Java, Spring Boot, JPA and Hibernate**

Aligned with your Java-first development plan

**Objective:** Understand how SQL is executed by a real Java backend application, and how ORM frameworks can introduce performance and transaction problems.

This part is deliberately not a complete Spring Boot course. It covers the SQL/database integration topics that belong in your SQL preparation.

### **Topic 6.1 — ORM-to-SQL mental model and database security**

Learn:

- What an ORM is and why it exists.
- SQL versus JDBC versus JPA versus Hibernate.
- JPA as a specification.
- Hibernate as an ORM implementation.
- Spring Data JPA as a repository abstraction.
- Spring JDBC and `JdbcClient`.
- How Java entity operations translate into SQL.
- How to inspect generated SQL.
- Hibernate SQL logging and bind parameters.
- SQL injection.
- Parameterized queries.
- `PreparedStatement`.
- Named parameters and JPQL.
- Why string concatenation is unsafe for SQL queries.

### **Topic 6.2 — The N+1 query problem and production fixes**

Learn:

- Lazy loading.
- Eager loading.
- One-to-one, one-to-many and many-to-one relationships.
- What causes the N+1 problem.
- Why fetching N parent records can accidentally trigger N extra queries.
- `JOIN FETCH`.
- `@EntityGraph`.
- `@BatchSize`.
- `hibernate.default_batch_fetch_size`.
- DTO projections.
- Spring Data interface projections.
- Fetch only the columns actually required by the response.
- Trade-offs between joins, batching and projections.

### **Topic 6.3 — Hibernate pagination, Spring Data scrolling and OSIV**

Learn:

- Pagination using `Pageable`.
- `Page` versus `Slice`.
- Why `Page` may need an additional `COUNT(*)` query.
- Collection `JOIN FETCH` combined with pagination.
- Why Hibernate may retrieve too many rows and paginate in memory.
- The two-query approach: page parent IDs, then fetch their associated data.
- `hibernate.query.fail_on_pagination_over_collection_fetch`.
- Spring Data `Window` and `ScrollPosition`.
- Keyset pagination integration.
- Open Session in View (OSIV).
- `spring.jpa.open-in-view=false`.
- Lazy initialization errors.
- Why DTOs should be created inside the appropriate transaction boundary.

### **Topic 6.4 — Transactions, locking, connection pools and schema migrations**

Learn:

- Spring `@Transactional`.
- Transaction boundaries.
- Spring transaction proxy behavior.
- Why self-invocation can bypass proxy-based transaction behavior.
- Default rollback rules for unchecked versus checked exceptions.
- `rollbackFor`.
- `Propagation.REQUIRED`.
- `Propagation.REQUIRES_NEW`.
- `readOnly = true`.
- Why repeated `saveAndFlush()` calls in a loop can hurt performance.
- Optimistic locking with `@Version`.
- Pessimistic locking with `PESSIMISTIC_WRITE`.
- Relationship between JPA locking and SQL `SELECT ... FOR UPDATE`.
- HikariCP connection pooling.
- Connection lifecycle.
- Connection-pool sizing fundamentals.
- Why increasing pool size cannot fix slow SQL.
- Database schema migrations.
- Flyway and Liquibase.
- Version-controlled schema changes.

*Reported question examples: Visa, Goldman Sachs, Optum and Wayfair (Hibernate/JPA and backend SQL topics); Microsoft SDE-2 and Razorpay (optimistic/pessimistic locking and transactional design).*

**Part 6 problem-solving and interview questions**

1. What is the N+1 query problem? Demonstrate it and fix it.
2. What is the difference between JPA and Hibernate?
3. Why is `JOIN FETCH` dangerous with collection pagination?
4. How do `Page` and `Slice` differ?
5. What happens if a checked exception is thrown inside `@Transactional`?
6. What is the self-invocation problem?
7. Compare optimistic and pessimistic locking.
8. How does `@Version` prevent lost updates?
9. What is HikariCP and why shouldn't the pool size be increased blindly?
10. How do Flyway and Liquibase manage database schema changes?

# **Your six-response learning division**

We'll study one complete part at a time, just as we did with DBMS.

| Response       | Coverage | Main outcome                                                                                 |
| -------------- | -------- | -------------------------------------------------------------------------------------------- |
| **Response 1** | Part 1   | Write correct basic and intermediate SQL; master NULL and filtering traps.                   |
| **Response 2** | Part 2   | Solve multi-table joins, aggregation, subqueries and CTE questions.                          |
| **Response 3** | Part 3   | Solve ranking, top-N, running totals, retention, streak and advanced analytical questions.   |
| **Response 4** | Part 4   | Write safe transactional SQL, handle concurrent requests and design schemas.                 |
| **Response 5** | Part 5   | Read execution plans, optimize queries and design indexes for scale.                         |
| **Response 6** | Part 6   | Understand SQL in Java/Spring Boot applications and avoid ORM/database performance problems. |

## **How I'll teach each response**

For every topic, subtopic and important problem pattern, I'll include:

1. Simple explanation from scratch.
2. PostgreSQL syntax and runnable examples.
3. Sample tables and expected outputs.
4. Step-by-step query construction: how to think before writing SQL.
5. Common interview traps and incorrect approaches.
6. Easy, medium and hard interview-style problems.
7. Company attribution in brackets when the supplied research identifies one.
8. Practical exercises for you to execute in PostgreSQL.
9. Short revision notes and interview questions.

**Most importantly:** SQL is a problem-solving skill. We won't just read the syntax and move on. I'll give you a requirement, help you identify the tables and relationships, derive the logic, and then construct the query step by step. As we progress, I'll reduce hints so you learn to solve unfamiliar questions independently.

## **Reference question bank to use alongside the syllabus**

Your Gemini file includes three useful practice sources:

- **Reported interview/OA examples:** Adobe, Oracle, ChargeBee, Walmart, PhonePe, Intuit, Wayfair, Infosys, HashedIn, Khatabook, BNY, Visa and Accenture.
- **Company-tagged practice examples:** Amazon, Google, Meta, Microsoft, Uber, Stripe, PayPal, JPMorgan, Bloomberg, Walmart, Wayfair, LinkedIn, TikTok and Snapchat.
- **LeetCode database questions:** 26 selected problems, including #176, #177, #184, #185, #262, #569, #579 and #601.&#x20;

  gemini_responses.md

  gemini_responses.md



We'll incorporate these into the appropriate responses rather than giving you a separate, disconnected list to memorize.

## **My recommendation for your preparation**

- Use PostgreSQL as your primary SQL environment.
- Practice every important query yourself; don't only read my solutions.
- Maintain concise, code-first Notion notes: query pattern, explanation and one common trap.
- Keep Java learning alongside SQL, but don't mix the complete Spring Boot curriculum into the first five SQL responses.
- Don't rush through window functions or query optimization just to finish within seven days. Take the time needed to solve the problems.

**The target is not to memorize 100 SQL queries. It is to understand the patterns well enough to solve a new problem you haven't seen before.**

This is the six-part SQL syllabus we'll follow. We won't start the lessons until you ask.