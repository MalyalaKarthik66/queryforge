# **SQL — Part 4 of 6**

## **Transactional SQL, Concurrency, Schema Design and MySQL Differences**

Part 4 is especially important for backend engineering. In Parts 1–3, you learned how to retrieve and analyse data. Now we'll learn how to **change data safely when multiple users and application requests interact with the database at the same time.**

Imagine these real situations:

- Two users try to book the same seat.
- Two requests try to debit money from the same wallet.
- Two workers try to process the same job.
- A payment API receives the same request twice because the client retries.
- Two customers try to rent the same vehicle for overlapping dates.

A normal `SELECT`, `INSERT` or `UPDATE` is not always enough to handle these situations safely. We need transactions, constraints, atomic SQL statements and locks.

We'll use PostgreSQL as the primary database and point out MySQL differences in the final section.

# **4.1 Atomic upserts, DML RETURNING and safe bulk operations**

## **1. INSERT, UPDATE, DELETE, TRUNCATE and DROP**

These commands modify database data or structure, but they do different things.

### **INSERT — add new rows**

```
INSERT INTO employees (employee_id, name, salary)
VALUES (1, 'Rahul', 50000);
```

You can insert multiple rows in one statement:

```
INSERT INTO employees (employee_id, name, salary)
VALUES
    (2, 'Priya', 60000),
    (3, 'Kiran', 55000),
    (4, 'Anjali', 70000);
```

### **UPDATE — modify existing rows**

```
UPDATE employees
SET salary = 65000
WHERE employee_id = 2;
```

Important: Always think carefully about the `WHERE` clause.

```
UPDATE employees
SET salary = 65000;
```

This updates every row in the table.

### **DELETE — remove rows**

```
DELETE FROM employees
WHERE employee_id = 3;
```

Without a `WHERE` clause, it removes all rows:

```
DELETE FROM employees;
```

The table itself remains.

### **TRUNCATE — remove all rows efficiently**

```
TRUNCATE TABLE employees;
```

- Removes all rows.
- Does not remove the table structure.
- Usually faster than deleting rows one by one.
- PostgreSQL supports rolling it back when executed inside a transaction.
- It takes a strong table-level lock.
- It does not support a `WHERE` condition.

### **DROP — remove the table itself**

```
DROP TABLE employees;
```

This removes the table definition and its data.

### **Comparison**

| Command  | Removes data? | Removes table structure? | Can use WHERE? |
| -------- | ------------- | ------------------------ | -------------- |
| DELETE   | Yes           | No                       | Yes            |
| TRUNCATE | All rows      | No                       | No             |
| DROP     | Yes           | Yes                      | No             |

**Remember:** `DELETE` removes selected rows, `TRUNCATE` empties the table, and `DROP` removes the table.

## **2. What is an UPSERT?**

UPSERT means:

- UPDATE if a matching record already exists.
- INSERT if it does not exist.

Suppose we have a table storing a user's current settings.

```
CREATE TABLE user_settings (
    user_id INT PRIMARY KEY,
    theme VARCHAR(20),
    language VARCHAR(20)
);
```

Initial data:

```
INSERT INTO user_settings
VALUES (101, 'light', 'English');
```

Now the user changes their theme to dark.

We want:

- If user 101 exists, update their settings.
- If user 101 does not exist, insert a new record.

This is an UPSERT.

### **PostgreSQL: INSERT ... ON CONFLICT**

```
INSERT INTO user_settings (user_id, theme, language)
VALUES (101, 'dark', 'English')
ON CONFLICT (user_id)
DO UPDATE SET
    theme = EXCLUDED.theme,
    language = EXCLUDED.language;
```

Let's understand each part.

- `INSERT INTO`: attempt to insert a row.
- `ON CONFLICT (user_id)`: handle a conflict with the unique constraint on `user_id`.
- `DO UPDATE`: update the existing row instead.
- `EXCLUDED.theme`: the theme value from the row we attempted to insert.

After execution:

| user_id | theme | language |
| ------- | ----- | -------- |
| 101     | dark  | English  |

**UPSERT flow**

Attempt INSERT

Does a unique constraint conflict?

**No conflict**

INSERT new row

**Conflict**

UPDATE existing row

### **ON CONFLICT DO NOTHING**

Sometimes we don't want to update anything if the record already exists.

```
INSERT INTO user_settings (user_id, theme, language)
VALUES (101, 'dark', 'English')
ON CONFLICT (user_id)
DO NOTHING;
```

If user 101 already exists, PostgreSQL skips the insertion.

This is useful when duplicate records should simply be ignored.

### **ON CONFLICT DO UPDATE with a condition**

Suppose you only want to update a stored price when the incoming price is newer.

```
INSERT INTO product_prices (product_id, price, updated_at)
VALUES (10, 500, NOW())
ON CONFLICT (product_id)
DO UPDATE SET
    price = EXCLUDED.price,
    updated_at = EXCLUDED.updated_at
WHERE EXCLUDED.updated_at > product_prices.updated_at;
```

The update happens only if the incoming timestamp is newer.

## **3. Why application-level check-then-insert is unsafe**

Consider this application logic:

```
1. Check whether user_id = 101 exists.
2. If it doesn't exist, INSERT user_id = 101.
```

It looks reasonable, but imagine two requests arrive simultaneously.

**Race condition: check-then-insert**

**Request A**

Checks user 101

Doesn't exist

Prepares INSERT

**Request B**

Checks user 101

Doesn't exist

Prepares INSERT

Both requests attempt INSERT

**Without a unique constraint:** duplicate rows may be inserted.

**With a unique constraint:** one insert succeeds and the other gets a unique-constraint error.

The correct approach is to let the database enforce uniqueness and perform the operation atomically:

```
INSERT INTO user_settings (user_id, theme, language)
VALUES (101, 'dark', 'English')
ON CONFLICT (user_id)
DO UPDATE SET theme = EXCLUDED.theme;
```

The unique constraint and `ON CONFLICT` work together to handle the race safely.

**Key lesson:** Application-side checks are not a replacement for database constraints.

## **4. RETURNING — get the affected rows back**

PostgreSQL supports `RETURNING` with `INSERT`, `UPDATE` and `DELETE`.

Why is this useful?

Normally, after inserting a row, an application might execute another `SELECT` to retrieve the inserted data.

With `RETURNING`, we can get it in the same statement.

### **INSERT RETURNING**

```
INSERT INTO employees (name, salary)
VALUES ('Rahul', 50000)
RETURNING employee_id, name, salary;
```

Example output:

| employee_id | name  | salary |
| ----------- | ----- | ------ |
| 15          | Rahul | 50000  |

### **UPDATE RETURNING**

```
UPDATE employees
SET salary = salary + 5000
WHERE employee_id = 15
RETURNING employee_id, name, salary;
```

Returns the updated row.

### **DELETE RETURNING**

```
DELETE FROM employees
WHERE employee_id = 15
RETURNING *;
```

Returns the deleted row.

This is useful for backend APIs because the application can immediately receive the database-generated ID or the updated record.

## **5. Idempotent writes and idempotency keys**

This is especially important in payment systems.

**Idempotency** means that repeating the same operation with the same idempotency key does not create multiple effects.

Imagine a customer clicks Pay.

1. The application sends a payment request.
2. The server processes the payment.
3. The network response gets lost.
4. The client retries the same request.
5. Without protection, the customer might be charged twice.

We solve this using an idempotency key.

### **Example table**

```
CREATE TABLE payments (
    payment_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idempotency_key UUID NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    status VARCHAR(20) NOT NULL
);
```

The application generates one unique key for a payment attempt.

Example:

```
idempotency_key = 7d3c...a921
```

Insert:

```
INSERT INTO payments (
    idempotency_key,
    user_id,
    amount,
    status
)
VALUES (
    '7d3c0000-0000-4000-8000-00000000a921',
    101,
    500.00,
    'SUCCESS'
)
ON CONFLICT (idempotency_key)
DO NOTHING
RETURNING payment_id, status;
```

If the key is new, a row is inserted.

If the same key is submitted again, no second payment row is inserted.

**Important production detail:** `DO NOTHING` alone does not return the previous payment row. The application should fetch the existing payment by its idempotency key when `RETURNING` returns no row.

Also, the key should be associated with the request's meaning. If the same key is reused with a different amount or user, the application should reject that mismatch rather than silently treating it as the same request.

## **6. Bulk inserts and updates**

When inserting many records, prefer a multi-row insert over sending many individual inserts.

```
INSERT INTO products (product_id, name, price)
VALUES
    (1, 'Keyboard', 1500),
    (2, 'Mouse', 700),
    (3, 'Monitor', 12000);
```

For larger data imports, PostgreSQL also supports `COPY`, which is generally much faster for bulk loading.

### **Bulk update using UPDATE FROM**

Suppose we want to update many product prices.

```
UPDATE products AS p
SET price = v.new_price
FROM (
    VALUES
        (1, 1600::NUMERIC),
        (2, 750::NUMERIC),
        (3, 11500::NUMERIC)
) AS v(product_id, new_price)
WHERE p.product_id = v.product_id;
```

This updates multiple rows in one statement.

The values are joined to the target table using `product_id`.

## **7. Batched deletes for large tables**

Imagine a logs table containing 100 million rows. You want to delete records older than one year.

A huge delete can create substantial WAL, dead tuples and vacuum work.

Instead, delete in batches:

```
WITH batch AS (
    SELECT log_id
    FROM application_logs
    WHERE created_at < NOW() - INTERVAL '1 year'
    ORDER BY log_id
    LIMIT 5000
)
DELETE FROM application_logs AS l
USING batch AS b
WHERE l.log_id = b.log_id;
```

Run this statement repeatedly until no more rows are deleted.

In a real application, each batch can be committed separately. Make sure the filter column is indexed when appropriate, and monitor database load.

For very large retention workloads, partitioning and dropping old partitions may be more efficient than deleting individual rows.

## **8. Transaction boundaries and rollback**

A transaction groups multiple statements into one logical operation.

Example: transferring money between two accounts.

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

Both operations should succeed together.

If something goes wrong:

```
ROLLBACK;
```

This undoes the transaction's changes.

### **Why transaction boundaries matter**

Consider this incorrect application flow:

```
1. Debit account A.
2. Commit.
3. Credit account B.
4. Credit operation fails.
```

Now money has been removed from A but not added to B.

Correct flow:

```
BEGIN
  Debit A
  Credit B
COMMIT
```

If either operation fails, roll back both.

**Remember:** A transaction should represent one logical business operation.

# **4.2 Row-level locking and SQL concurrency patterns**

## **1. Why do concurrent requests create race conditions?**

A race condition occurs when the result of an operation depends on the timing or interleaving of multiple requests.

Example: A seat-booking system has one available seat.

Two users try to book it at almost the same time.

A naive implementation:

```
SELECT *
FROM seats
WHERE seat_id = 10
  AND status = 'AVAILABLE';
```

If both requests read the row before either updates it, both may believe the seat is available.

Both then try:

```
UPDATE seats
SET status = 'BOOKED'
WHERE seat_id = 10;
```

The database needs a strategy to prevent both requests from successfully claiming the same seat.

There are two major tools:

1. **Constraints** — enforce rules such as one booking per seat.
2. **Locks and transactions** — coordinate concurrent operations.

A good production solution often uses both.

## **2. SELECT ... FOR UPDATE**

`FOR UPDATE` locks the selected rows so another transaction cannot concurrently modify or acquire a conflicting row lock on them.

Example:

```
BEGIN;

SELECT *
FROM seats
WHERE seat_id = 10
FOR UPDATE;
```

Now the transaction has locked that seat row.

Another transaction trying to lock or update that row will generally have to wait until this transaction commits or rolls back.

We can now safely check the status and update it:

```
UPDATE seats
SET status = 'BOOKED'
WHERE seat_id = 10
  AND status = 'AVAILABLE';

COMMIT;
```

The status condition is still useful as a defensive check.

### **Two-session example**

**Session A**

```
BEGIN;
SELECT * FROM seats
WHERE seat_id = 10
FOR UPDATE;
```

Row locked by A

**Session B**

```
BEGIN;
SELECT * FROM seats
WHERE seat_id = 10
FOR UPDATE;
```

Waits for A to finish

**Session A**

```
UPDATE seats
SET status = 'BOOKED'
WHERE seat_id = 10;
COMMIT;
```

A commits; B can continue

**Session B** then sees the committed row state and should reject the booking if it is no longer available.

Important: A lock is held until the transaction ends. It is not released just because the `SELECT` statement finishes.

## **3. SELECT ... FOR SHARE**

`FOR SHARE` also acquires row-level locks, but it is less restrictive than `FOR UPDATE`.

- Multiple transactions can hold compatible `FOR SHARE` locks on the same row.
- A transaction trying to update or delete that row must wait.
- It is useful when you want to protect a row from modification while allowing other transactions to read and share-lock it.

Example:

```
BEGIN;

SELECT *
FROM products
WHERE product_id = 10
FOR SHARE;

-- Read and use the product data.

COMMIT;
```

For a typical booking or balance modification, `FOR UPDATE` is the more common choice.

## **4. NOWAIT and SKIP LOCKED**

These are options that change what happens when a selected row is already locked.

### **NOWAIT**

Normally, a query using `FOR UPDATE` waits for a conflicting lock to be released.

With `NOWAIT`, it immediately returns an error instead of waiting.

```
SELECT *
FROM seats
WHERE seat_id = 10
FOR UPDATE NOWAIT;
```

Use this when the application should quickly tell the user that the resource is currently busy.

### **SKIP LOCKED**

`SKIP LOCKED` skips rows that another transaction has already locked.

```
SELECT *
FROM jobs
WHERE status = 'PENDING'
FOR UPDATE SKIP LOCKED;
```

This is particularly useful for job queues.

If Worker A has locked Job 1, Worker B can skip Job 1 and select another available job.

## **5. Preventing double booking**

Let's design a simple seat-booking table.

```
CREATE TABLE seat_bookings (
    booking_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seat_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    booked_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

Suppose only one active booking should exist for a seat.

A partial unique index can enforce this rule:

```
CREATE UNIQUE INDEX one_active_booking_per_seat
ON seat_bookings (seat_id)
WHERE status = 'BOOKED';
```

Now even if two application requests race, PostgreSQL will not allow two rows with `status = 'BOOKED'` for the same seat.

To book:

```
INSERT INTO seat_bookings (seat_id, user_id, status)
VALUES (10, 101, 'BOOKED')
ON CONFLICT (seat_id) WHERE status = 'BOOKED'
DO NOTHING
RETURNING booking_id;
```

If the insert returns a row, the booking succeeded. If it returns no row, another active booking already exists.

This demonstrates an important production principle:

**Use a database constraint to enforce the invariant, not just application logic.**

You may also use a separate `seats` table and lock its row with `FOR UPDATE`. Which approach is best depends on the booking lifecycle, temporary holds, cancellations and expiry rules.

## **6. Preventing double spending**

Suppose a wallet has ₹1,000.

Two simultaneous requests try to spend ₹800 each.

If both requests read ₹1,000 before either updates the balance, both might approve the purchase.

A safe approach is to perform a conditional atomic update:

```
UPDATE wallets
SET balance = balance - 800
WHERE wallet_id = 1
  AND balance >= 800
RETURNING balance;
```

What happens?

- If enough money exists, the balance is reduced and the new balance is returned.
- If there is not enough money, zero rows are updated.

The condition and update happen as one database statement. Under PostgreSQL's normal `READ COMMITTED` behavior, a concurrent update waits and rechecks the condition against the latest committed row version.

For a wallet transfer between two accounts, use a transaction and lock/update both accounts safely. We'll revisit this in the ledger design.

**Important:** A wallet balance should not be treated as the only financial record. Production payment systems commonly maintain a transaction ledger as well.

## **7. Database-backed job queues with multiple workers**

Suppose a table contains pending jobs.

```
CREATE TABLE jobs (
    job_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

We have three workers:

- Worker A
- Worker B
- Worker C

All want to process pending jobs.

Without coordination, two workers could select the same pending job.

We can use `FOR UPDATE SKIP LOCKED`.

### **Worker query**

```
BEGIN;

SELECT job_id, payload
FROM jobs
WHERE status = 'PENDING'
ORDER BY created_at, job_id
LIMIT 1
FOR UPDATE SKIP LOCKED;
```

The worker locks one available job.

Then it marks the job as processing:

```
UPDATE jobs
SET status = 'PROCESSING'
WHERE job_id = 25;

COMMIT;
```

Another worker skips that locked row and selects a different job.

**How SKIP LOCKED distributes jobs**

**Worker A**

Job 1

**Worker B**

Job 2

**Worker C**

Job 3

Each worker claims a different unlocked job.

For production, claiming the job and changing its status should happen atomically. You can combine selection and update into one statement:

```
WITH next_job AS (
    SELECT job_id
    FROM jobs
    WHERE status = 'PENDING'
    ORDER BY created_at, job_id
    LIMIT 1
    FOR UPDATE SKIP LOCKED
)
UPDATE jobs AS j
SET status = 'PROCESSING'
FROM next_job
WHERE j.job_id = next_job.job_id
RETURNING j.*;
```

This query claims one job and returns it.

A production queue also needs:

- A retry policy.
- A way to recover jobs stuck in `PROCESSING`.
- A maximum retry count.
- A failure/dead-letter state.
- Idempotent job processing, because workers can crash after performing work but before recording completion.

## **8. Deadlocks**

A deadlock occurs when two or more transactions wait for each other in a cycle.

Example:

- Transaction A locks Account 1 and then requests Account 2.
- Transaction B locks Account 2 and then requests Account 1.

**Deadlock example**

**Transaction A**

Locks Account 1

Waits for Account 2

**Transaction B**

Locks Account 2

Waits for Account 1

Deadlock cycle

Neither transaction can proceed until the database detects and resolves it.

PostgreSQL detects deadlocks and aborts one transaction to break the cycle. The application must handle that failure.

### **How do we prevent deadlocks?**

**Acquire locks in a consistent order.**

For example, always lock the smaller account ID first.

Instead of manually locking in different orders, use:

```
BEGIN;

SELECT *
FROM accounts
WHERE account_id IN (1, 2)
ORDER BY account_id
FOR UPDATE;

-- Perform transfer.

COMMIT;
```

Both transactions now attempt to acquire the account locks in the same order.

Other good practices:

1. Keep transactions short.
2. Do not ask for user input while holding locks.
3. Avoid external HTTP calls while holding database locks.
4. Access multiple rows in a consistent order.
5. Handle deadlock errors and retry the entire transaction when appropriate.

### **Why should we avoid HTTP calls inside a locked transaction?**

Imagine:

```
BEGIN
Lock wallet row
Call external payment API
Wait 8 seconds
Update wallet
COMMIT
```

During those 8 seconds, other requests may be blocked from accessing that wallet.

A better design is to keep database transactions short and use an appropriate workflow for external services, such as an outbox pattern or a payment state machine. Do not assume a database rollback can undo an external HTTP request.

## **9. How isolation levels and locks work together**

You have already studied isolation levels in DBMS. Here is the practical connection:

- Isolation levels control what changes a transaction can see and which anomalies can occur.
- Row locks coordinate access to particular rows.
- Constraints enforce rules even when concurrent requests race.

For example, `SERIALIZABLE` does not mean you never need constraints. A unique constraint is still the right way to guarantee uniqueness.

Likewise, `FOR UPDATE` does not automatically protect against every possible business-rule violation. You must lock the correct rows and enforce the relevant invariants.

# **4.3 Production schema design and feature-based SQL**

This section is about translating application requirements into database tables, relationships, constraints and queries.

## **4.3.1 Relational schema design**

### **1. Identify entities and relationships**

Suppose we are designing an online learning platform.

We might identify these entities:

- Users
- Courses
- Modules
- Enrollments
- Progress

Each entity normally becomes a table.

```
CREATE TABLE users (
    user_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE courses (
    course_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(200) NOT NULL
);
```

Now we need to represent relationships.

### **2. One-to-one relationship**

One user has one profile.

```
CREATE TABLE user_profiles (
    user_id BIGINT PRIMARY KEY REFERENCES users(user_id),
    bio TEXT,
    profile_image_url TEXT
);
```

Here, `user_id` is both the primary key and foreign key.

That means:

- A profile must belong to a user.
- One user can have at most one profile.

### **3. One-to-many relationship**

One department has many employees.

```
CREATE TABLE departments (
    department_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_name VARCHAR(100) NOT NULL
);

CREATE TABLE employees (
    employee_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    department_id BIGINT REFERENCES departments(department_id)
);
```

The foreign key is on the many side: `employees.department_id`.

### **4. Many-to-many relationship**

A user can enroll in many courses. A course can have many users.

We create a junction table:

```
CREATE TABLE enrollments (
    user_id BIGINT REFERENCES users(user_id),
    course_id BIGINT REFERENCES courses(course_id),
    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, course_id)
);
```

Why use a composite primary key?

It prevents the same user from enrolling in the same course twice.

**Many-to-many relationship**

**Users**

**Enrollments**

**Courses**

Enrollments connects users and courses, and stores relationship-specific data such as enrolled_at.

## **5. Constraints: PRIMARY KEY, FOREIGN KEY, UNIQUE, NOT NULL and CHECK**

Constraints enforce rules inside the database.

### **PRIMARY KEY**

Uniquely identifies each row and cannot be NULL.

```
user_id BIGINT PRIMARY KEY
```

### **FOREIGN KEY**

Ensures a referenced record exists.

```
course_id BIGINT REFERENCES courses(course_id)
```

### **UNIQUE**

Prevents duplicate values.

```
email VARCHAR(255) UNIQUE
```

### **NOT NULL**

Requires a value.

```
name VARCHAR(100) NOT NULL
```

### **CHECK**

Enforces a condition on a value.

```
price NUMERIC(10, 2) CHECK (price >= 0)
```

You can also combine conditions:

```
CREATE TABLE products (
    product_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name TEXT NOT NULL,
    price NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    stock INT NOT NULL CHECK (stock >= 0)
);
```

Now the database rejects negative prices and negative stock.

**Why is this important?** Because business rules should not depend entirely on every application endpoint being implemented correctly.

## **6. Composite primary keys and unique constraints**

A composite key uses more than one column.

```
CREATE TABLE course_modules (
    course_id BIGINT REFERENCES courses(course_id),
    module_id BIGINT,
    title TEXT NOT NULL,
    PRIMARY KEY (course_id, module_id)
);
```

This allows module 1 to exist in multiple courses, but prevents duplicate module IDs within the same course.

A composite unique constraint is similar:

```
ALTER TABLE users
ADD CONSTRAINT unique_org_email
UNIQUE (org_id, email);
```

This means the same email cannot appear twice within one organization, while the same email may be used in a different organization.

## **7. Referential actions: CASCADE, RESTRICT and SET NULL**

What happens when a parent row is deleted while child rows reference it?

PostgreSQL provides referential actions.

### **ON DELETE CASCADE**

Deleting the parent also deletes the child rows.

```
CREATE TABLE order_items (
    item_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT REFERENCES orders(order_id)
        ON DELETE CASCADE,
    product_name TEXT NOT NULL
);
```

If an order is deleted, its order items are deleted too.

Use carefully: this can delete a large amount of dependent data.

### **ON DELETE RESTRICT**

Prevent deletion of a parent if child rows still reference it.

```
department_id BIGINT REFERENCES departments(department_id)
    ON DELETE RESTRICT
```

### **ON DELETE SET NULL**

When the parent is deleted, the child foreign-key value becomes NULL.

```
manager_id BIGINT REFERENCES employees(employee_id)
    ON DELETE SET NULL
```

The child column must allow NULL for this to work.

| Action   | Effect on child rows                      |
| -------- | ----------------------------------------- |
| CASCADE  | Deletes child rows                        |
| RESTRICT | Prevents parent deletion while referenced |
| SET NULL | Sets the foreign key to NULL              |

## **8. Appropriate data types**

Choose types according to the meaning of the data.

| Requirement                 | PostgreSQL type  | Example           |
| --------------------------- | ---------------- | ----------------- |
| Whole-number ID             | BIGINT           | `user_id`         |
| Money/precise decimal       | NUMERIC          | `amount`          |
| Approximate measurement     | DOUBLE PRECISION | sensor reading    |
| Date only                   | DATE             | birthday          |
| Date and time with timezone | TIMESTAMPTZ      | payment time      |
| True/false                  | BOOLEAN          | is_active         |
| Structured JSON             | JSONB            | flexible metadata |
| Text                        | TEXT             | description       |
| Unique identifier           | UUID             | external ID       |

For money, prefer `NUMERIC` rather than floating-point types when exact decimal arithmetic is required.

For timestamps representing real-world instants, `TIMESTAMPTZ` is generally a good choice.

## **9. Index selection based on query patterns**

An index should support actual queries, not just exist because a column looks important.

Suppose we frequently execute:

```
SELECT *
FROM orders
WHERE customer_id = 101
ORDER BY created_at DESC;
```

A useful composite index may be:

```
CREATE INDEX idx_orders_customer_created
ON orders (customer_id, created_at DESC);
```

This index is designed for the filter and sort together.

For a query:

```
SELECT *
FROM employees
WHERE department_id = 10;
```

An index on `department_id` may help:

```
CREATE INDEX idx_employees_department
ON employees (department_id);
```

Remember:

- Indexes can speed up reads.
- Indexes consume storage.
- Indexes add work to INSERT, UPDATE and DELETE.
- The correct index depends on query patterns and selectivity.

We'll study indexing and execution plans in Part 5.

# **4.3.2 Four production-style interview designs**

## **Design 1: Rental and booking system**

Imagine an application where customers rent bikes or cars.

### **Requirements**

- A vehicle can have multiple rentals over time.
- Two active rentals must not overlap for the same vehicle.
- We need to find available vehicles.
- We need to find overdue rentals.

### **Schema**

```
CREATE TABLE vehicles (
    vehicle_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vehicle_name TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE rentals (
    rental_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vehicle_id BIGINT NOT NULL REFERENCES vehicles(vehicle_id),
    customer_id BIGINT NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    returned_at TIMESTAMPTZ,
    CHECK (end_time > start_time)
);
```

### **Find vehicles that are not currently rented**

```
SELECT v.*
FROM vehicles AS v
WHERE v.status = 'ACTIVE'
AND NOT EXISTS (
    SELECT 1
    FROM rentals AS r
    WHERE r.vehicle_id = v.vehicle_id
      AND r.returned_at IS NULL
      AND NOW() >= r.start_time
      AND NOW() < r.end_time
);
```

This checks that no current, unreturned rental covers the current time.

### **Find overdue rentals**

```
SELECT
    rental_id,
    vehicle_id,
    customer_id,
    end_time
FROM rentals
WHERE returned_at IS NULL
  AND end_time < NOW()
ORDER BY end_time;
```

### **Detect overlapping rental intervals**

Two intervals overlap if:

\\[ \text{existing.start} < \text{new\.end} \quad\text{AND}\quad \text{existing.end} > \text{new\.start} \\]

For example, an existing rental from 10 AM to 2 PM overlaps a requested rental from 1 PM to 4 PM.

In PostgreSQL, range types and exclusion constraints provide a powerful solution:

```
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE rentals
ADD CONSTRAINT no_overlapping_rentals
EXCLUDE USING gist (
    vehicle_id WITH =,
    tstzrange(start_time, end_time, '[)') WITH &&
)
WHERE (returned_at IS NULL);
```

This prevents overlapping rental intervals for the same vehicle among rows that have not been returned.

The `[)` range includes the start time but excludes the end time. Therefore, a rental ending at 2 PM and another beginning at 2 PM do not overlap.

**Interview takeaway:** A `NOT EXISTS` availability query helps find vehicles, but a database constraint is what protects the system against concurrent overlapping bookings.

## **Design 2: Multi-tenant SaaS**

A multi-tenant application serves multiple organizations from the same database.

Example:

- Organization A has its employees and projects.
- Organization B has its own employees and projects.
- Both use the same application.

The biggest concern is **tenant isolation**.

### **Schema**

```
CREATE TABLE organizations (
    org_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    org_name TEXT NOT NULL
);

CREATE TABLE org_users (
    org_id BIGINT NOT NULL REFERENCES organizations(org_id),
    user_id BIGINT NOT NULL,
    email TEXT NOT NULL,
    PRIMARY KEY (org_id, user_id),
    UNIQUE (org_id, email)
);

CREATE TABLE projects (
    org_id BIGINT NOT NULL REFERENCES organizations(org_id),
    project_id BIGINT NOT NULL,
    project_name TEXT NOT NULL,
    PRIMARY KEY (org_id, project_id)
);
```

Notice that the project key includes `org_id`.

This helps prevent a project ID from being confused across organizations.

### **Query projects for one organization**

```
SELECT *
FROM projects
WHERE org_id = 10;
```

### **Join users and projects within the same tenant**

```
SELECT
    u.email,
    p.project_name
FROM org_users AS u
JOIN projects AS p
  ON p.org_id = u.org_id
WHERE u.org_id = 10;
```

A common mistake is joining on a local ID but forgetting the tenant ID.

Always scope tenant-owned queries by the authenticated organization ID, and include the tenant key in joins and relationships where appropriate.

PostgreSQL also supports Row-Level Security (RLS), which can add a database-enforced tenant filter. It is a useful additional protection, but it must be configured carefully: application roles, policies, connection pooling and tenant context all matter.

## **Design 3: Payment system and double-entry ledger**

A payment system should preserve an auditable record of money movement.

Instead of only storing the current wallet balance, a ledger records debits and credits.

### **Core idea**

Suppose ₹500 moves from Account A to Account B.

| Account | Entry  | Amount |
| ------- | ------ | ------ |
| A       | Debit  | 500    |
| B       | Credit | 500    |

For every completed transfer, total debits must equal total credits.

### **Schema**

```
CREATE TABLE accounts (
    account_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    currency CHAR(3) NOT NULL
);

CREATE TABLE ledger_transactions (
    transaction_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idempotency_key UUID NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ledger_entries (
    entry_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id BIGINT NOT NULL
        REFERENCES ledger_transactions(transaction_id),
    account_id BIGINT NOT NULL REFERENCES accounts(account_id),
    entry_type VARCHAR(10) NOT NULL
        CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    amount NUMERIC(14, 2) NOT NULL CHECK (amount > 0)
);
```

### **Read account entries**

```
SELECT
    account_id,
    SUM(
        CASE
            WHEN entry_type = 'CREDIT' THEN amount
            WHEN entry_type = 'DEBIT' THEN -amount
        END
    ) AS net_change
FROM ledger_entries
GROUP BY account_id;
```

This calculates the net movement for each account from the entries.

### **Important consistency rules**

A production ledger should enforce or validate that:

1. Every entry belongs to a transaction.
2. Every entry references a valid account.
3. Amounts are positive.
4. Each completed transfer has balanced debits and credits.
5. The same payment request is not applied twice.
6. The ledger is append-only or has tightly controlled correction procedures.

A normal row-level `CHECK` constraint cannot enforce that the sum of multiple rows in a transaction is zero. That requires a carefully designed transaction workflow, a deferred constraint trigger or another database-enforced mechanism.

### **Atomic transfer concept**

For a simple wallet system with stored balances:

```
BEGIN;

-- Lock both accounts in a consistent order.
SELECT account_id, balance
FROM wallets
WHERE account_id IN (1, 2)
ORDER BY account_id
FOR UPDATE;

-- Check sufficient funds.
-- Debit source and credit destination.
-- Insert the corresponding ledger records.

COMMIT;
```

The complete process must be inside one transaction. A real implementation also checks account existence, currency compatibility, sufficient funds and idempotency.

**Interview takeaway:** The ledger is the auditable record of money movement; the wallet balance is a value that must remain consistent with those movements.

## **Design 4: Progress tracking, forms and leaderboards**

Imagine a learning platform with:

- Users
- Courses
- Modules
- User progress
- Forms
- Questions and answers

### **Schema**

```
CREATE TABLE modules (
    module_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_id BIGINT NOT NULL REFERENCES courses(course_id),
    title TEXT NOT NULL,
    UNIQUE (course_id, module_id)
);

CREATE TABLE module_progress (
    user_id BIGINT NOT NULL REFERENCES users(user_id),
    course_id BIGINT NOT NULL,
    module_id BIGINT NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_at TIMESTAMPTZ,
    PRIMARY KEY (user_id, course_id, module_id),
    FOREIGN KEY (course_id, module_id)
        REFERENCES modules(course_id, module_id)
);
```

The composite foreign key ensures that the selected module belongs to the specified course.

### **Calculate course completion percentage**

```
SELECT
    user_id,
    course_id,
    COUNT(*) AS total_modules,
    COUNT(*) FILTER (WHERE completed) AS completed_modules,
    ROUND(
        100.0 * COUNT(*) FILTER (WHERE completed)
        / NULLIF(COUNT(*), 0),
        2
    ) AS completion_percentage
FROM module_progress
GROUP BY user_id, course_id;
```

This calculates progress from the progress rows that exist.

If you need every enrolled user to appear, including users with zero completed modules, start from enrollments and `LEFT JOIN` progress instead.

### **Forms and questions**

A simple form structure:

```
CREATE TABLE forms (
    form_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title TEXT NOT NULL
);

CREATE TABLE questions (
    question_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    form_id BIGINT NOT NULL REFERENCES forms(form_id),
    question_text TEXT NOT NULL,
    question_type VARCHAR(20) NOT NULL
);

CREATE TABLE form_answers (
    answer_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    form_id BIGINT NOT NULL REFERENCES forms(form_id),
    question_id BIGINT NOT NULL REFERENCES questions(question_id),
    user_id BIGINT NOT NULL REFERENCES users(user_id),
    answer_text TEXT
);
```

In a stricter design, add a composite foreign key so that a question must belong to the same form as the answer.

### **Global leaderboard**

Suppose we have a `user_scores` table:

```
CREATE TABLE user_scores (
    user_id BIGINT PRIMARY KEY REFERENCES users(user_id),
    total_score BIGINT NOT NULL DEFAULT 0
);
```

Find the top 10:

```
SELECT
    user_id,
    total_score,
    DENSE_RANK() OVER (ORDER BY total_score DESC) AS leaderboard_rank
FROM user_scores
ORDER BY total_score DESC
LIMIT 10;
```

### **Friends leaderboard**

Assume a `friendships` table stores each friendship once with `user_id` less than `friend_id`.

```
SELECT
    us.user_id,
    us.total_score,
    DENSE_RANK() OVER (ORDER BY us.total_score DESC) AS friend_rank
FROM user_scores AS us
WHERE us.user_id IN (
    SELECT friend_id
    FROM friendships
    WHERE user_id = 101

    UNION

    SELECT user_id
    FROM friendships
    WHERE friend_id = 101

    UNION

    SELECT 101
)
ORDER BY us.total_score DESC;
```

This includes the user and their friends.

# **4.3.3 SQL versus NoSQL schema defence**

This is often an interview discussion: Why did you choose PostgreSQL instead of MongoDB, or the other way around?

## **1. Relational versus document model**

[Database schema design 101 for relational databases — PlanetScale](https://images.openai.com/static-rsc-4/D0Tkhyn5GZ2ae1pKi7BUtR72eD6clZSs8NvmN5PrBFIU501sN4n0P0m4nqeVw2mg7vyl-vwwQO4m7dUnJNdUPfiI2eWTQ4niJznO0Wh8CxRMAQxftajMPXQUt4-N5m1q_wcfr0eurWrsjGjfN7QXJw_G8whcNUC0_E8rWfs0PDA?purpose=inline)

**Relational database**

Data is organized into tables with relationships, constraints and keys.

[Introduction to MongoDB Tutorial (2025) | DbSchema](https://images.openai.com/static-rsc-4/nXlRUC4kdmen6UHDfbgSB_rI3ZVg2hMr5_JmdQYch_IumAm65pwSnwDVf4p2HMxAfaYYQJTC-NWd-UFjhkzcPL6hLqVDxOB3bIceT30tFhIgUAWNWvM6Hl6BqRy6huq01nLGK4C2u35jUZ_znQPL95zD3yUhzmrPkPP816-d-x8?purpose=inline)

**Document database**

Data is stored as documents, often with nested objects and arrays.

### **Relational example**

An order and its items may be stored separately:

```
orders
------
order_id
customer_id
created_at

order_items
-----------
item_id
order_id
product_id
quantity
```

You join the tables when you need the complete order.

### **Document example**

A document might contain nested items:

```
{
  "order_id": 101,
  "customer_id": 5,
  "items": [
    {"product_id": 10, "quantity": 2},
    {"product_id": 11, "quantity": 1}
  ]
}
```

This can make retrieving an entire order straightforward.

## **2. When PostgreSQL is suitable**

PostgreSQL is a strong choice when you need:

- Relational data and complex joins.
- Foreign keys and constraints.
- Multi-row transactions.
- Strong consistency for business operations.
- Aggregation and analytical SQL.
- Structured data with some flexible JSON fields.

Examples: payments, inventory, bookings, orders, accounts.

## **3. When a document database may be suitable**

A document database may be useful when:

- Records have naturally variable structures.
- Data is commonly retrieved as a whole document.
- Nested data is central to the application.
- The application benefits from document-oriented access patterns.
- The team has a clear scaling and consistency strategy for that database.

Example: user-generated content with flexible metadata or product catalog attributes that vary significantly by category.

## **4. Transactions and consistency**

Do not assume that NoSQL means no transactions, or that SQL automatically makes every application safe.

Both relational and document databases can support transactions, but the supported transaction scope and behavior differ by product.

The real question is:

**What consistency guarantees and access patterns does this application require?**

## **5. Vertical versus horizontal scaling**

- **Vertical scaling:** Give one database server more CPU, RAM or storage.
- **Horizontal scaling:** Distribute data or workload across multiple machines.

Relational databases can also scale horizontally using replicas, sharding and distributed architectures, but those approaches introduce design and operational complexity.

### **Interview-style database choice**

| Application                              | Reasonable starting choice        | Why                                             |
| ---------------------------------------- | --------------------------------- | ----------------------------------------------- |
| Payment ledger                           | PostgreSQL                        | Transactions, constraints, relational integrity |
| Inventory                                | PostgreSQL                        | Stock consistency and transactional updates     |
| Booking system                           | PostgreSQL                        | Constraints, locks and overlap protection       |
| Flexible user-generated content          | PostgreSQL JSONB or a document DB | Depends on query and structure                  |
| Product catalog with variable attributes | PostgreSQL or document DB         | Depends on access patterns                      |

Don't answer simply "SQL is better" or "NoSQL is faster." Explain the data model, consistency needs, queries, scaling requirements and operational trade-offs.

# **4.4 PostgreSQL versus MySQL InnoDB: practical differences**

You are focusing on PostgreSQL, but backend interviews may ask you to compare it with MySQL.

Here are the differences from your syllabus.

## **1. PostgreSQL heap tables versus InnoDB clustered primary-key storage**

[PostgreSQL Indexes and MVCC: How Queries Stay Fast and Consistent | by Vedant Thakkar | Medium](https://images.openai.com/static-rsc-4/OoSiiqk9Hit-YEtbyDCYOdtPrzV6T-SBY9oaTgAbC16Q_k8O4GqUBVTXBbBpe7boAhYooY0-gYSa7Le-zadz6pfipCDe_piU3hORrMXnjKQ-bP1blkx0nUjHF3kWWsq-f2DW3oUPJr4w92Mwn05WfEllRGcMb8RaxB-vgPhsvuc?purpose=inline)

**PostgreSQL**

Table rows live in a heap. Indexes are separate structures that point to heap tuples.

[MySQL Indexing for Performance · Kyle Schmidt](https://images.openai.com/static-rsc-4/-w6N5GpPh9fNPmzrFQU60vMe9ZnDJo9DQGNVAh-pBYA5UYgXifEg99-ZAFHqrh2ZgAC-SRHzr7kCvyzAEqakp-2-NpG6IZVAurDixNTM6qj45vLjkwjb9LwMcwX-2gnAaPEFwI-eJ7PoyZJdSIzruw3HWvj9jqMkk3W5mlldZz8?purpose=inline)

**InnoDB**

The table is organized by its clustered primary-key index. Secondary indexes contain the primary-key value to locate the row.

This is connected to what you learned in DBMS Response 2.

### **PostgreSQL**

- Heap stores the table rows.
- Primary key creates a unique index.
- Other indexes are also separate from the heap.

### **InnoDB**

- The primary-key B+Tree is the clustered table structure.
- Rows are stored in primary-key order within that structure.
- Secondary index entries include the primary key.

**Interview point:** A long primary key can increase the size of InnoDB secondary indexes because the primary-key value is stored in them.

## **2. FULL OUTER JOIN**

PostgreSQL supports:

```
SELECT *
FROM employees AS e
FULL OUTER JOIN departments AS d
ON e.department_id = d.department_id;
```

This returns:

- Matching rows.
- Unmatched employees.
- Unmatched departments.

MySQL does not directly support `FULL OUTER JOIN`.

You can emulate it with `LEFT JOIN` and `RIGHT JOIN` combined using `UNION`:

```
SELECT e.*, d.*
FROM employees AS e
LEFT JOIN departments AS d
ON e.department_id = d.department_id

UNION

SELECT e.*, d.*
FROM employees AS e
RIGHT JOIN departments AS d
ON e.department_id = d.department_id;
```

`UNION` removes duplicate rows. If you want to preserve duplicates, use `UNION ALL` and add a condition to exclude matched rows from one side.

## **3. Repeatable Read: PostgreSQL versus InnoDB**

Both databases support `REPEATABLE READ`, but their concurrency implementations differ.

### **PostgreSQL**

PostgreSQL uses snapshot isolation for `REPEATABLE READ`.

- A transaction sees a consistent snapshot.
- Repeated reads of the same row remain stable.
- PostgreSQL's Repeatable Read also prevents phantom reads.
- Write skew can still occur.

### **MySQL InnoDB**

InnoDB uses MVCC consistent reads and also uses gap locks and next-key locks in certain locking-read and write operations under Repeatable Read.

A next-key lock combines:

- A lock on an index record.
- A lock on the gap before that record.

This helps prevent certain concurrent inserts into ranges.

**Important distinction:** Do not assume every ordinary InnoDB `SELECT` takes a blocking row lock. A normal consistent read generally uses an MVCC snapshot. Locking reads such as `SELECT ... FOR UPDATE` behave differently.

## **4. Identity columns and UUID generation**

PostgreSQL supports identity columns:

```
CREATE TABLE users (
    user_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name TEXT NOT NULL
);
```

MySQL commonly uses:

```
CREATE TABLE users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);
```

Both generate numeric identifiers automatically.

PostgreSQL supports UUID columns and UUID generation through functions/extensions depending on version and configuration:

```
CREATE TABLE users (
    user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL
);
```

MySQL has a native `UUID()` function that returns a UUID value as text; applications commonly store UUIDs in `CHAR(36)` or `BINARY(16)` depending on their design.

## **5. IS DISTINCT FROM versus**

PostgreSQL supports:

```
SELECT NULL IS DISTINCT FROM NULL;
```

Result:

```
false
```

It treats two NULLs as equal for this comparison.

MySQL has the NULL-safe equality operator:

```
SELECT NULL <=> NULL;
```

Result:

```
1
```

For PostgreSQL:

```
a IS DISTINCT FROM b
```

means the values are different, treating NULL as a comparable value.

MySQL:

```
a <=> b
```

means the values are equal, treating NULL as comparable.

So they are opposite comparison forms:

| PostgreSQL                 | MySQL           | Meaning              |
| -------------------------- | --------------- | -------------------- |
| `a IS DISTINCT FROM b`     | `NOT (a <=> b)` | Different, NULL-safe |
| `a IS NOT DISTINCT FROM b` | `a <=> b`       | Equal, NULL-safe     |

## **6. INTERVAL and ILIKE**

PostgreSQL supports interval arithmetic:

```
SELECT NOW() + INTERVAL '7 days';
```

MySQL commonly uses:

```
SELECT NOW() + INTERVAL 7 DAY;
```

PostgreSQL supports `ILIKE` for case-insensitive pattern matching:

```
SELECT *
FROM users
WHERE name ILIKE 'rahul%';
```

MySQL's `LIKE` comparison is often case-insensitive depending on the column's collation. The exact behavior depends on the chosen collation.

## **7. LIMIT and OFFSET**

Both databases support:

```
SELECT *
FROM employees
ORDER BY employee_id
LIMIT 10 OFFSET 20;
```

This skips 20 rows and returns the next 10.

MySQL also supports:

```
SELECT *
FROM employees
LIMIT 20, 10;
```

This means offset 20, limit 10.

PostgreSQL's `LIMIT ... OFFSET ...` form is the clearer portable choice.

For large datasets, offset pagination can become inefficient. We'll study keyset pagination in Part 5.

# **Part 4 problem-solving questions — worked solutions**

Now let's solve the eight questions from your syllabus.

## **Problem 1: Implement an idempotent payment insertion**

**Requirement:** A payment request may be retried. The same request must not create a second payment.

```
CREATE TABLE payments (
    payment_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idempotency_key UUID NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    status VARCHAR(20) NOT NULL
);
```

Insert:

```
INSERT INTO payments (
    idempotency_key,
    user_id,
    amount,
    status
)
VALUES (
    '7d3c0000-0000-4000-8000-00000000a921',
    101,
    500,
    'SUCCESS'
)
ON CONFLICT (idempotency_key)
DO NOTHING
RETURNING *;
```

If no row is returned, fetch the existing payment:

```
SELECT *
FROM payments
WHERE idempotency_key =
    '7d3c0000-0000-4000-8000-00000000a921';
```

The application must also verify that the existing payment belongs to the same logical request, such as the same user and amount.

## **Problem 2: Prevent two users from booking the same seat**

A strong approach is a unique constraint on active bookings.

```
CREATE UNIQUE INDEX one_active_booking
ON seat_bookings (seat_id)
WHERE status = 'BOOKED';
```

Then:

```
INSERT INTO seat_bookings (seat_id, user_id, status)
VALUES (10, 101, 'BOOKED')
ON CONFLICT (seat_id) WHERE status = 'BOOKED'
DO NOTHING
RETURNING booking_id;
```

Only one concurrent request can successfully create the active booking.

## **Problem 3: Write a job-queue query using FOR UPDATE SKIP LOCKED**

```
WITH next_job AS (
    SELECT job_id
    FROM jobs
    WHERE status = 'PENDING'
    ORDER BY created_at, job_id
    LIMIT 1
    FOR UPDATE SKIP LOCKED
)
UPDATE jobs AS j
SET status = 'PROCESSING'
FROM next_job
WHERE j.job_id = next_job.job_id
RETURNING j.*;
```

This atomically claims one available job.

## **Problem 4: Design a bike-rental database and query available vehicles**

Schema:

```
CREATE TABLE bikes (
    bike_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    bike_name TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE bike_rentals (
    rental_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    bike_id BIGINT NOT NULL REFERENCES bikes(bike_id),
    customer_id BIGINT NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    returned_at TIMESTAMPTZ,
    CHECK (end_time > start_time)
);
```

Find bikes available for a requested time interval:

```
SELECT b.*
FROM bikes AS b
WHERE b.status = 'ACTIVE'
AND NOT EXISTS (
    SELECT 1
    FROM bike_rentals AS r
    WHERE r.bike_id = b.bike_id
      AND r.returned_at IS NULL
      AND r.start_time < TIMESTAMPTZ '2026-12-20 14:00:00+05:30'
      AND r.end_time > TIMESTAMPTZ '2026-12-20 10:00:00+05:30'
);
```

This finds bikes with no overlapping unreturned rental in the requested period.

For concurrent booking, enforce the no-overlap rule in the database as shown earlier.

## **Problem 5: Design a payment ledger with constraints**

Use:

- `accounts`
- `ledger_transactions`
- `ledger_entries`

The important constraints include:

```
CHECK (amount > 0)
```

```
CHECK (entry_type IN ('DEBIT', 'CREDIT'))
```

```
UNIQUE (idempotency_key)
```

```
FOREIGN KEY (account_id) REFERENCES accounts(account_id)
```

Then ensure each completed transfer balances total debits and credits. That multi-row rule needs transaction-level validation or a suitable deferred database mechanism, not just a simple row-level CHECK.

## **Problem 6: Find overdue rentals**

```
SELECT
    rental_id,
    vehicle_id,
    customer_id,
    end_time
FROM rentals
WHERE returned_at IS NULL
  AND end_time < NOW()
ORDER BY end_time;
```

A rental is overdue if its end time has passed and it has not been returned.

## **Problem 7: Why is ON CONFLICT safer than a separate existence check?**

Because a separate check and insert are two independent operations.

Two requests can both observe that a row does not exist, then both attempt insertion.

`ON CONFLICT` works with a unique constraint to handle the conflict atomically at the database level.

## **Problem 8: How do you prevent a deadlock in a multi-row transfer?**

Always acquire locks in a consistent order.

```
BEGIN;

SELECT account_id, balance
FROM wallets
WHERE account_id IN (1, 2)
ORDER BY account_id
FOR UPDATE;

-- Validate and perform the transfer.

COMMIT;
```

Also:

- Keep the transaction short.
- Avoid network calls while holding locks.
- Handle deadlock errors.
- Retry the complete transaction where appropriate.

# **Part 4 — interview revision**

## **1. Important questions and short answers**

| Interview question                                            | Key answer                                                                                        |
| ------------------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| What is an UPSERT?                                            | Insert a row or update it if a unique conflict occurs.                                            |
| What is `ON CONFLICT`?                                        | PostgreSQL syntax for handling unique or exclusion conflicts during insertion.                    |
| What is `EXCLUDED`?                                           | The row proposed for insertion in an `ON CONFLICT DO UPDATE` clause.                              |
| What is idempotency?                                          | Repeating the same logical request does not repeat its effect.                                    |
| Why use an idempotency key?                                   | To prevent retries from creating duplicate operations, such as payments.                          |
| What does `RETURNING` do?                                     | Returns inserted, updated or deleted rows.                                                        |
| What is `FOR UPDATE`?                                         | Acquires row locks that prevent conflicting modifications until transaction end.                  |
| What is `FOR SHARE`?                                          | Acquires a shared row lock compatible with other share locks.                                     |
| What is `NOWAIT`?                                             | Fail immediately instead of waiting for a conflicting lock.                                       |
| What is `SKIP LOCKED`?                                        | Skip rows that are already locked; useful for multiple job workers.                               |
| What is a deadlock?                                           | Transactions wait for each other in a cycle.                                                      |
| How do you reduce deadlocks?                                  | Acquire locks in a consistent order and keep transactions short.                                  |
| What is a composite key?                                      | A key formed from multiple columns.                                                               |
| What is a partial unique index?                               | A unique index that applies only to rows satisfying a condition.                                  |
| What is a multi-tenant database?                              | One application/database serving multiple organizations with tenant-scoped data.                  |
| What is double-entry bookkeeping?                             | Every financial transaction has balanced debit and credit entries.                                |
| What is the difference between PostgreSQL and InnoDB storage? | PostgreSQL uses heap tables with separate indexes; InnoDB uses a clustered primary-key structure. |

## **2. Common mistakes to avoid**

1. Checking whether a record exists in the application and assuming that prevents concurrent duplicates.
2. Forgetting a unique constraint when using `ON CONFLICT`.
3. Assuming `DO NOTHING` returns the existing row. It does not.
4. Holding row locks while making slow external HTTP calls.
5. Assuming `FOR UPDATE` locks the entire table. It locks selected rows, with additional table-level locking behavior.
6. Assuming `SKIP LOCKED` guarantees exactly-once job execution. It does not; workers still need retry and recovery logic.
7. Assuming a `CHECK` constraint can validate sums across multiple rows.
8. Forgetting tenant IDs in joins and filters.
9. Assuming a query that checks availability also prevents concurrent double booking.
10. Assuming a database rollback can undo an external payment API call.

# **3. Practical PostgreSQL exercises**

Try these in PostgreSQL, preferably using pgAdmin or `psql`.

**Exercise checklist**

0/14 completed

Create a products table with a primary key, unique product name, non-negative price and non-negative stock.

Insert multiple products using one INSERT statement.

Use UPDATE ... RETURNING to increase the price of selected products.

Use ON CONFLICT DO NOTHING to avoid duplicate product insertion.

Use ON CONFLICT DO UPDATE to update an existing product's price.

Create a payments table with a unique idempotency key.

Simulate two sessions attempting to lock the same row using FOR UPDATE.

Use FOR UPDATE NOWAIT and observe what happens when another session holds the lock.

Create a jobs table and claim jobs using SKIP LOCKED.

Create a rental table and write a query to find overlapping rental intervals.

Create a multi-tenant projects table with a composite primary key.

Create accounts and ledger entries with foreign keys and CHECK constraints.

Write a transaction that transfers money between two accounts.

Write a query to find overdue rentals.

Reset checklist

## **4. Quick quiz**

Try answering these without looking at the notes.

**Part 4 knowledge check**

0/7 answered

**1. Which PostgreSQL feature handles a unique conflict during INSERT?**

ON DELETE

ON CONFLICT

ON CASCADE

ON UPDATE

**2. What does EXCLUDED refer to in ON CONFLICT DO UPDATE?**

The existing table

The proposed inserted row

A deleted row

A temporary table

**3. Which lock option skips rows locked by another transaction?**

NOWAIT

FOR SHARE

SKIP LOCKED

CASCADE

**4. What is the main purpose of an idempotency key?**

Speed up SELECT

Prevent duplicate logical operations

Delete duplicate rows later

Create a foreign key

**5. What is a deadlock?**

A slow query

A missing index

Transactions waiting on each other in a cycle

A duplicate primary key

**6. Which design can enforce no overlapping time ranges for the same vehicle in PostgreSQL?**

A normal SELECT alone

An exclusion constraint

A LIMIT clause

A GROUP BY clause

**7. Which key is appropriate for one user's enrollment in one course?**

Only course_id

Only user_id

Composite key (user_id, course_id)

A random text column

Check answers

# **Part 4 — final revision sheet**

**The concepts you should be able to explain and implement**

- INSERT, UPDATE, DELETE, TRUNCATE and DROP.
- PostgreSQL UPSERT using `ON CONFLICT`.
- `DO NOTHING`, `DO UPDATE` and `EXCLUDED`.
- `RETURNING` and idempotency keys.
- Race conditions caused by check-then-insert.
- Bulk insert/update and batched deletion.
- Transactions and rollback.
- `FOR UPDATE` and `FOR SHARE`.
- `NOWAIT` and `SKIP LOCKED`.
- Preventing double booking and double spending.
- Database-backed job queues.
- Deadlocks and consistent lock ordering.
- One-to-one, one-to-many and many-to-many relationships.
- Primary keys, foreign keys and other constraints.
- Composite keys and referential actions.
- Rental, SaaS, ledger and progress-tracking schemas.
- SQL versus NoSQL trade-offs.
- PostgreSQL versus MySQL InnoDB differences.

## **What comes next?**

**SQL Part 5 of 6**

Next

# **SQL Performance, Indexing and Query Optimization**

We'll cover:

1. B-Tree, composite, partial, covering and expression indexes.
2. `EXPLAIN` and `EXPLAIN ANALYZE`.
3. Sequential scans, index scans and bitmap scans.
4. Query plans, joins and sorting internally.
5. Index selectivity and query optimization.
6. OFFSET versus keyset pagination.
7. N+1 queries and production SQL performance.

**My recommendation:** Before moving to Part 5, make sure you can explain the booking race condition, implement an idempotent payment insert, and write the `SKIP LOCKED` job-claim query without looking at the notes. These are excellent practical exercises for backend interviews.