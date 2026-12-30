# **SQL — Part 6 of 6**

## **SQL in Java, Spring Boot, JPA and Hibernate**

Final part of the six-part SQL roadmap

You've completed:

1. SQL foundations, filtering and NULL logic.
2. Joins, aggregation, subqueries and CTEs.
3. Window functions and advanced SQL problem-solving.
4. Transactional SQL, concurrency and schema design.
5. SQL performance, indexing and query optimization.

Now we'll connect everything to real Java backend development.

Since your backend direction is Java and Spring Boot, this part focuses on how a Java application communicates with PostgreSQL, how Hibernate generates SQL, and how to avoid common database problems in production.

**Important:** This is not a complete Spring Boot course. We're covering the database integration topics that belong to your SQL preparation.

## **First understand the architecture**

Imagine a user opens an e-commerce application and requests their orders.

The request travels through several layers:

**Client**

Browser / Mobile application

**Spring Boot Controller**

Receives HTTP request

**Service Layer**

Business logic and transactions

**Repository / DAO Layer**

JPA, Hibernate, JDBC or Spring JDBC

**PostgreSQL**

Executes SQL and stores data

The important thing is that SQL still runs inside the database.

JPA and Hibernate help Java applications interact with the database. They do not replace SQL or PostgreSQL.

# **6.1 ORM-to-SQL mental model and database security**

## **1. What is an ORM?**

ORM stands for **Object-Relational Mapping**.

In Java, we work with objects and classes.

In PostgreSQL, we work with tables and rows.

An ORM maps Java objects to database records.

For example, imagine this Java class:

```
public class User {
    private Long id;
    private String name;
    private String email;
}
```

And this PostgreSQL table:

```
CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    name VARCHAR(100),
    email VARCHAR(255)
);
```

The ORM maps:

| Java                | PostgreSQL               |
| ------------------- | ------------------------ |
| Class `User`        | Table `users`            |
| Object              | Row                      |
| Field `name`        | Column `name`            |
| Object ID           | Primary key              |
| Object relationship | Foreign key relationship |

Without an ORM, you would manually write SQL and convert database rows into Java objects.

An ORM handles much of this repetitive work.

## **2. SQL versus JDBC versus JPA versus Hibernate versus Spring Data JPA**

These names are related, but they are not the same.

**How the technologies fit together**

**Spring Data JPA**

Repository abstraction

**JPA**

Java persistence specification / API

**Hibernate**

Common JPA implementation and ORM

**JDBC**

Java database connectivity API

**PostgreSQL JDBC Driver**

**PostgreSQL Database**

Let's understand each one.

### **SQL**

SQL is the language used to communicate with relational databases.

```
SELECT *
FROM users
WHERE id = 10;
```

### **JDBC**

JDBC stands for Java Database Connectivity.

It is a Java API that allows Java applications to communicate with databases.

Example:

```
Connection connection = DriverManager.getConnection(
    "jdbc:postgresql://localhost:5432/mydb",
    "postgres",
    "password"
);

PreparedStatement ps = connection.prepareStatement(
    "SELECT * FROM users WHERE id = ?"
);

ps.setLong(1, 10L);

ResultSet rs = ps.executeQuery();
```

Here:

- `Connection` represents a database connection.
- `PreparedStatement` represents a parameterized SQL statement.
- `ResultSet` contains the returned rows.

JDBC is relatively low-level: you write SQL and process the results yourself.

### **JPA**

JPA stands for Jakarta Persistence (formerly Java Persistence API).

It is a specification that defines how Java objects are persisted and retrieved.

It defines concepts such as:

- Entities.
- Entity relationships.
- Persistence context.
- EntityManager.
- JPQL.
- Transaction integration.

JPA is a specification, not an ORM implementation by itself.

### **Hibernate**

Hibernate is a popular ORM framework and a JPA implementation.

It implements the JPA APIs and generates SQL to perform database operations.

For example:

```
User user = entityManager.find(User.class, 10L);
```

Hibernate can translate this operation into a SQL query to retrieve the user.

### **Spring Data JPA**

Spring Data JPA makes repository operations easier.

Instead of manually implementing common CRUD operations, you can define:

```
public interface UserRepository
        extends JpaRepository<User, Long> {
}
```

You get methods such as:

```
userRepository.findById(10L);
userRepository.findAll();
userRepository.save(user);
userRepository.deleteById(10L);
```

Spring Data JPA uses the JPA provider, commonly Hibernate, underneath.

### **Spring JDBC and JdbcClient**

Sometimes you want to write SQL directly without using an ORM.

Spring provides JDBC abstractions for this.

For example, Spring's `JdbcClient` offers a convenient way to execute SQL with parameters and map results.

```
List<User> users = jdbcClient.sql("""
        SELECT id, name, email
        FROM users
        WHERE status = :status
        """)
    .param("status", "ACTIVE")
    .query(User.class)
    .list();
```

This is useful when:

- You need complex SQL.
- You want direct control over the query.
- You use PostgreSQL-specific features.
- You need reporting or analytical queries.

**Remember:** JPA/Hibernate and JDBC are different approaches. You can use them together in the same application when appropriate.

## **3. How does a Java entity operation become SQL?**

Let's create a JPA entity.

```
import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(unique = true)
    private String email;

    // Getters and setters
}
```

What do the annotations mean?

| Annotation        | Meaning                           |
| ----------------- | --------------------------------- |
| `@Entity`         | This class is a persistent entity |
| `@Table`          | Maps it to a database table       |
| `@Id`             | Primary key                       |
| `@GeneratedValue` | How the ID is generated           |
| `@Column`         | Maps a field to a column          |

Now:

```
User user = new User();
user.setName("Rahul");
user.setEmail("rahul@gmail.com");

userRepository.save(user);
```

Hibernate may generate an INSERT similar to:

```
INSERT INTO users (email, name)
VALUES (?, ?);
```

The actual SQL and timing depend on the ID-generation strategy, entity state and flush behavior.

For example, with `GenerationType.IDENTITY`, Hibernate often needs to execute the insert earlier to obtain the generated ID.

## **4. How do you inspect generated SQL?**

This is important for performance debugging.

In Spring Boot, you can enable Hibernate SQL logging in `application.properties`:

```
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

For logging through your logging framework, you can use:

```
logging.level.org.hibernate.SQL=DEBUG
```

To inspect bind parameter values in a development environment, Hibernate 6 commonly uses:

```
logging.level.org.hibernate.orm.jdbc.bind=TRACE
```

Be careful: parameter logs can expose passwords, tokens, personal information or payment data. Avoid enabling sensitive bind logging in production.

You should inspect the generated SQL whenever you suspect:

- Too many database queries.
- Unexpected joins.
- Missing filters.
- N+1 queries.
- Slow pagination.
- Unexpected updates.

## **5. SQL injection**

This is an important database security topic.

Suppose your application accepts an email address from a user.

Unsafe code:

```
String sql =
    "SELECT * FROM users WHERE email = '"
    + email + "'";
```

What if someone enters:

```
' OR '1'='1
```

The resulting SQL may become:

```
SELECT *
FROM users
WHERE email = '' OR '1'='1';
```

Now the condition is true for every row.

This is called SQL injection.

### **Correct solution: PreparedStatement**

```
String sql =
    "SELECT * FROM users WHERE email = ?";

PreparedStatement ps =
    connection.prepareStatement(sql);

ps.setString(1, email);

ResultSet rs = ps.executeQuery();
```

Here, the database treats the supplied email as a parameter value, not as SQL syntax.

### **Spring Data JPA parameterized query**

```
@Query("""
    SELECT u
    FROM User u
    WHERE u.email = :email
    """)
Optional<User> findByEmail(
    @Param("email") String email
);
```

The parameter is bound separately.

### **Named parameters in Spring JDBC**

```
String sql = """
    SELECT *
    FROM users
    WHERE email = :email
    """;

List<User> result = namedParameterJdbcTemplate.query(
    sql,
    Map.of("email", email),
    userRowMapper
);
```

### **Important distinction: Parameters cannot replace SQL identifiers**

This is not valid for choosing an arbitrary column name:

```
SELECT * FROM users ORDER BY ?;
```

A parameter represents a value, not a table name, column name or SQL keyword.

If a user chooses a sorting field, validate it against a fixed allowlist:

```
String sortColumn;

switch (requestedSort) {
    case "name" -> sortColumn = "name";
    case "created" -> sortColumn = "created_at";
    default -> sortColumn = "user_id";
}
```

Then use the validated column in the SQL statement.

**Interview takeaway:** Never build SQL by concatenating untrusted input. Use parameters for values and allowlists for dynamic SQL identifiers.

# **6.2 The N+1 query problem and production fixes**

This is one of the most important Hibernate interview topics.

## **1. First understand entity relationships**

Imagine we have two tables:

**departments**

| department_id | name |
| ------------- | ---- |
| 1             | IT   |
| 2             | HR   |

**employees**

| employee_id | name  | department_id |
| ----------- | ----- | ------------- |
| 101         | Rahul | 1             |
| 102         | Priya | 1             |
| 103         | Kiran | 2             |

An employee belongs to one department.

One department can have multiple employees.

This is a many-to-one relationship from Employee to Department.

## **2. Lazy loading**

Lazy loading means the related data is not necessarily fetched immediately.

Example:

```
@Entity
public class Employee {

    @Id
    private Long id;

    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
}
```

When you fetch an employee:

```
Employee employee =
    employeeRepository.findById(101L).orElseThrow();
```

Hibernate may initially fetch only the employee row.

The department data is loaded when you access:

```
employee.getDepartment().getName();
```

This is called lazy loading.

Hibernate commonly uses proxies or other lazy-loading mechanisms to do this.

## **3. Eager loading**

Eager loading means the related data is requested eagerly as part of the entity-loading operation.

```
@ManyToOne(fetch = FetchType.EAGER)
@JoinColumn(name = "department_id")
private Department department;
```

Be careful: `EAGER` does not guarantee that Hibernate will always use one SQL JOIN. It may use additional queries depending on the query and loading strategy.

Also, eager loading everything can fetch unnecessary data.

## **4. What is the N+1 query problem?**

Suppose you want to retrieve 100 employees and their department names.

Your code:

```
List<Employee> employees =
    employeeRepository.findAll();

for (Employee employee : employees) {
    System.out.println(
        employee.getDepartment().getName()
    );
}
```

What might happen?

1. One query retrieves all 100 employees.
2. When you access each employee's department, Hibernate may issue another query.
3. If there are 100 employees and each access triggers a separate query, that means 1 + 100 queries.

That's the N+1 problem.

**N+1 query example**

Query 1: Fetch 100 employees

Employee 1 → Query 2

Employee 2 → Query 3

Employee 3 → Query 4

...

Employee 100 → Query 101

101 queries in this example

It can become very slow when the application processes thousands of records.

## **5. Fix 1: JOIN FETCH**

JPA provides `JOIN FETCH` to fetch the associated entity in the same query.

```
@Query("""
    SELECT e
    FROM Employee e
    JOIN FETCH e.department
    """)
List<Employee> findAllWithDepartment();
```

Hibernate can generate SQL similar to:

```
SELECT e.*, d.*
FROM employees e
JOIN departments d
  ON e.department_id = d.department_id;
```

Now you retrieve employees and their departments together.

This can eliminate the N+1 queries for that relationship.

Use `LEFT JOIN FETCH` if you also want employees without a department:

```
@Query("""
    SELECT e
    FROM Employee e
    LEFT JOIN FETCH e.department
    """)
List<Employee> findAllWithDepartment();
```

## **6. Fix 2: @EntityGraph**

Another approach is `@EntityGraph`.

```
@EntityGraph(attributePaths = {"department"})
List<Employee> findAll();
```

This tells Spring Data JPA that the department association should be fetched for this query.

It is useful when you want to control the fetch plan without writing a JPQL fetch join.

## **7. Fix 3: @BatchSize**

Instead of fetching each department separately, Hibernate can fetch multiple related records in batches.

Example:

```
@BatchSize(size = 20)
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "department_id")
private Department department;
```

Or configure a default batch size:

```
spring.jpa.properties.hibernate.default_batch_fetch_size=20
```

Conceptually, instead of issuing 100 separate department queries, Hibernate can load related departments using batches.

For example, a batch query may look like:

```
SELECT *
FROM departments
WHERE department_id IN (1, 2, 3, 4, 5);
```

The exact number of queries depends on the number of distinct associations and how Hibernate groups them.

## **8. Fix 4: DTO projections**

Sometimes you don't need complete entities.

Suppose your API only returns:

```
{
  "employeeName": "Rahul",
  "departmentName": "IT"
}
```

Why load every employee field and the complete Department entity?

Instead, use a DTO.

```
public record EmployeeDTO(
    String employeeName,
    String departmentName
) {}
```

Repository:

```
@Query("""
    SELECT new com.example.dto.EmployeeDTO(
        e.name,
        d.name
    )
    FROM Employee e
    JOIN e.department d
    """)
List<EmployeeDTO> findEmployeeDetails();
```

Hibernate can generate a query that retrieves only the required columns.

This avoids unnecessary entity loading.

## **9. Spring Data interface projections**

You can also use an interface projection.

```
public interface EmployeeView {
    String getName();
    String getDepartmentName();
}
```

A projection query can select the required values and expose them through the interface.

This is convenient for read-only API responses.

## **10. Which approach should you use?**

| Approach             | When useful                              |
| -------------------- | ---------------------------------------- |
| `JOIN FETCH`         | Fetch an association with its parent     |
| `@EntityGraph`       | Declare a query-specific fetch plan      |
| `@BatchSize`         | Load many lazy associations in batches   |
| DTO projection       | Fetch only columns needed for a response |
| Interface projection | Lightweight Spring Data read model       |

**Interview takeaway:** N+1 is not solved by blindly changing everything to EAGER. Choose a fetch strategy based on the query and data you actually need.

# **6.3 Hibernate pagination, Spring Data scrolling and OSIV**

## **1. Pagination using Pageable**

Imagine your `orders` table contains 1 million records.

Your API should return only 20 orders per request.

Spring Data JPA provides `Pageable`.

Repository:

```
public interface OrderRepository
        extends JpaRepository<Order, Long> {

    Page<Order> findByStatus(
        String status,
        Pageable pageable
    );
}
```

Service or controller usage:

```
Pageable pageable =
    PageRequest.of(0, 20);

Page<Order> result =
    orderRepository.findByStatus("PAID", pageable);
```

Meaning:

- `0` = first page (page numbering starts at zero).
- `20` = page size.

The SQL will be similar to:

```
SELECT *
FROM orders
WHERE status = 'PAID'
ORDER BY order_id
LIMIT 20 OFFSET 0;
```

For the next page:

```
Pageable pageable =
    PageRequest.of(1, 20);
```

This is related to the OFFSET pagination you learned in Part 5.

## **2. Page versus Slice**

Spring Data JPA provides both `Page` and `Slice`.

### **Page**

A `Page` contains:

- Current page data.
- Total number of records.
- Total number of pages.
- Page number.
- Page size.

Example:

```
Page<Order> page =
    orderRepository.findByStatus(
        "PAID",
        PageRequest.of(0, 20)
    );

long totalOrders = page.getTotalElements();
int totalPages = page.getTotalPages();
```

To calculate the total number of matching records, Spring Data may execute an additional query:

```
SELECT COUNT(*)
FROM orders
WHERE status = 'PAID';
```

That can be expensive for large datasets.

### **Slice**

A `Slice` tells you:

- Current content.
- Whether another slice exists.
- Whether a previous slice exists.

It generally does not need the total count query.

```
Slice<Order> slice =
    orderRepository.findByStatus(
        "PAID",
        PageRequest.of(0, 20)
    );

boolean hasNext = slice.hasNext();
```

### **Comparison**

| Feature                 | Page             | Slice                        |
| ----------------------- | ---------------- | ---------------------------- |
| Returns records         | Yes              | Yes                          |
| Total record count      | Yes              | No                           |
| Total pages             | Yes              | No                           |
| May execute COUNT query | Yes              | Usually no                   |
| Suitable for            | Admin dashboards | Feeds and infinite scrolling |

**Remember:** Use `Page` when you need total counts. Use `Slice` when you only need to know whether more results exist.

## **3. The dangerous combination: JOIN FETCH and collection pagination**

This is a very important Hibernate problem.

Imagine:

- One department has 100 employees.
- One department is represented by one parent row.
- Employees are a collection associated with that department.

Entity:

```
@Entity
public class Department {

    @Id
    private Long id;

    private String name;

    @OneToMany(mappedBy = "department")
    private List<Employee> employees;
}
```

Now suppose you write:

```
@Query("""
    SELECT d
    FROM Department d
    JOIN FETCH d.employees
    """)
Page<Department> findDepartments(Pageable pageable);
```

What is the problem?

The SQL join produces one result row for each matching department-employee combination.

For example:

| Department | Employee |
| ---------- | -------- |
| IT         | Rahul    |
| IT         | Priya    |
| IT         | Kiran    |
| HR         | Anjali   |
| HR         | Vijay    |

If you apply SQL `LIMIT 10` to these joined rows, you are limiting joined rows, not necessarily distinct departments.

But your requirement is to get 10 departments, each with its employees.

Hibernate may therefore retrieve a large number of rows and apply pagination in memory to preserve the correct parent results.

This can be very expensive.

Hibernate can warn you about this behavior.

### **Enable failure instead of silently accepting it**

```
spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true
```

This tells Hibernate to throw an exception when pagination over a collection fetch would otherwise be performed in memory.

It helps catch this performance problem early.

## **4. Correct solution: two-query approach**

Instead of fetching parents and collections together while paginating, do it in two steps.

**Step 1: Fetch a page of department IDs.**

```
@Query("""
    SELECT d.id
    FROM Department d
    ORDER BY d.id
    """)
Page<Long> findDepartmentIds(Pageable pageable);
```

**Step 2: Fetch those departments and their employees.**

```
@Query("""
    SELECT DISTINCT d
    FROM Department d
    LEFT JOIN FETCH d.employees
    WHERE d.id IN :ids
    """)
List<Department> findWithEmployees(
    @Param("ids") List<Long> ids
);
```

Service:

```
Page<Long> idPage =
    departmentRepository.findDepartmentIds(pageable);

List<Department> departments =
    departmentRepository.findWithEmployees(
        idPage.getContent()
    );
```

The first query selects the correct page of parent IDs.

The second query fetches the related collections for those parents.

One detail: `IN (...)` does not guarantee the original ID order. If the response needs that exact ordering, restore it in the application or explicitly order the second query.

## **5. Spring Data Window and ScrollPosition**

For large datasets, Spring Data also supports scrolling.

A `Window` represents a group of results, and a `ScrollPosition` represents where to continue.

Conceptually:

```
First window:
    Rows 1–20

Next window:
    Rows 21–40

Next window:
    Rows 41–60
```

Spring Data supports offset-based and keyset-based scrolling for supported query methods and data access paths.

A simplified repository method can look like:

```
Window<Order>
findFirst20ByStatusOrderByOrderIdAsc(
    String status,
    ScrollPosition position
);
```

You can start with an initial position and use the returned window's scroll position to continue.

For keyset scrolling, the sort must be stable and include a unique tie-breaker. The sort properties also need to be available in the result so Spring Data can construct the next position.

**Connection to Part 5:** Keyset scrolling is the Spring Data way of applying cursor-based pagination patterns to suitable repository queries.

## **6. Open Session in View (OSIV)**

This is another important Spring Boot topic.

OSIV stands for **Open Session in View**.

It refers to keeping the Hibernate session or persistence context open through the web request, rather than closing it immediately after the service transaction completes.

Why does this matter?

Imagine:

```
@GetMapping("/employees")
public List<EmployeeDTO> getEmployees() {
    List<Employee> employees =
        employeeService.getEmployees();

    return employees.stream()
        .map(e -> new EmployeeDTO(
            e.getName(),
            e.getDepartment().getName()
        ))
        .toList();
}
```

Suppose the service returns employees, but their departments are lazy-loaded.

When the controller accesses:

```
e.getDepartment().getName()
```

Hibernate may execute additional SQL queries.

If OSIV is enabled, these lazy queries may still run after the service transaction has finished, because the persistence context remains open for the request.

This can hide N+1 problems and cause database queries to happen in unexpected layers.

### **Disable OSIV**

In `application.properties`:

```
spring.jpa.open-in-view=false
```

Now the persistence context is not kept open for the entire web request.

You must ensure the required data is fetched while the service transaction is active.

### **What about LazyInitializationException?**

If you access a lazy association after the persistence context is closed, Hibernate may throw:

```
LazyInitializationException
```

This means Hibernate cannot load the requested relationship because the entity is no longer attached to an open persistence context.

The correct solution is usually to fetch the required data inside the service layer and return a DTO.

For example:

```
@Service
public class EmployeeService {

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<EmployeeDTO> getEmployees() {
        return repository.findEmployeeDetails();
    }
}
```

The repository query retrieves the employee and department names, and the service returns DTOs.

**Important:** Don't solve every lazy-loading error by switching everything to EAGER. Choose the correct query and fetch plan.

## **7. Why create DTOs inside the appropriate transaction boundary?**

A DTO is a simple object designed to carry data.

It does not need to behave like a managed JPA entity.

Example:

```
public record OrderDTO(
    Long orderId,
    String customerName,
    BigDecimal totalAmount
) {}
```

A service can fetch exactly these values and return the DTO.

Advantages:

- No unexpected lazy loading in the controller.
- Less unnecessary data.
- Easier API response design.
- Fewer accidental database queries.
- Better separation between persistence entities and API models.

# **6.4 Transactions, locking, connection pools and schema migrations**

This section connects Java transaction management to the PostgreSQL transaction and locking concepts you studied in Part 4.

## **1. Spring @Transactional**

In Spring Boot, `@Transactional` is used to define a transaction boundary.

Example:

```
@Service
public class TransferService {

    private final AccountRepository repository;

    public TransferService(AccountRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void transfer(
            Long fromId,
            Long toId,
            BigDecimal amount) {

        Account from = repository.findById(fromId)
            .orElseThrow();

        Account to = repository.findById(toId)
            .orElseThrow();

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
    }
}
```

Spring starts a transaction when the method is called through the transactional proxy.

If the method completes successfully, the transaction is committed.

If an applicable exception causes rollback, the transaction is rolled back.

Hibernate tracks changes to managed entities. At flush or commit, it generates the required SQL updates.

For example:

```
UPDATE accounts
SET balance = ?
WHERE account_id = ?;
```

You do not necessarily need to call `save()` for an already managed entity whose fields you changed inside the transaction.

## **2. What is a transaction boundary?**

A transaction boundary defines where a transaction begins and ends.

Imagine:

```
BEGIN
    Debit account A
    Credit account B
    Insert transfer record
COMMIT
```

All three operations should succeed together.

In Spring:

```
@Transactional
public void transferMoney() {
    debit();
    credit();
    saveTransferRecord();
}
```

This groups the database operations into one transaction when they participate in the same transaction manager and propagation context.

**Important:** Don't put a transaction around unrelated, lengthy operations unnecessarily. Long transactions can hold connections and locks for longer than needed.

## **3. Spring transaction proxy behavior**

Spring commonly implements declarative transactions using proxies.

The proxy intercepts calls to transactional methods and manages the transaction.

Consider:

```
@Service
public class PaymentService {

    public void processPayment() {
        savePayment();
    }

    @Transactional
    public void savePayment() {
        // Database operations
    }
}
```

Here, `processPayment()` calls `savePayment()` directly on the same object.

This is called **self-invocation**.

The call does not pass through the Spring proxy, so the `@Transactional` advice on `savePayment()` is not applied in the normal proxy-based setup.

### **How to fix it?**

A common solution is to put the transactional method in a separate Spring-managed service.

```
@Service
public class PaymentWriter {

    @Transactional
    public void savePayment() {
        // Database operations
    }
}
```

Then call it from another bean:

```
@Service
public class PaymentService {

    private final PaymentWriter writer;

    public PaymentService(PaymentWriter writer) {
        this.writer = writer;
    }

    public void processPayment() {
        writer.savePayment();
    }
}
```

Now the call goes through the Spring proxy.

## **4. Default rollback rules: checked versus unchecked exceptions**

By default, Spring rolls back a declarative transaction when an unchecked exception occurs.

Unchecked exceptions include:

- `RuntimeException`
- Its subclasses, such as `IllegalArgumentException`

By default, checked exceptions do not trigger rollback.

Example:

```
@Transactional
public void createOrder() throws Exception {
    saveOrder();

    throw new Exception("Something failed");
}
```

A checked `Exception` does not automatically cause rollback under the traditional default rules.

### **Use rollbackFor**

```
@Transactional(rollbackFor = Exception.class)
public void createOrder() throws Exception {
    saveOrder();

    throw new Exception("Something failed");
}
```

Now Spring is configured to roll back for that checked exception too.

You can also specify particular exception types:

```
@Transactional(
    rollbackFor = IOException.class
)
public void process() throws IOException {
    // ...
}
```

**Interview takeaway:** By default, unchecked exceptions trigger rollback; checked exceptions do not. Use `rollbackFor` when checked exceptions should cause rollback.

## **5. Propagation.REQUIRED**

Propagation determines what happens when a transactional method is called while a transaction already exists.

`REQUIRED` is the default propagation mode.

It means:

- If a transaction already exists, join it.
- If no transaction exists, create one.

Example:

```
@Transactional
public void placeOrder() {
    saveOrder();
    reduceInventory();
}
```

Suppose both `saveOrder()` and `reduceInventory()` use `REQUIRED`.

They normally participate in the same transaction.

If the operation fails and the transaction is rolled back, both database changes are rolled back.

## **6. Propagation.REQUIRES_NEW**

`REQUIRES_NEW` means:

- Suspend the existing transaction if one exists.
- Start a separate new transaction.
- Commit or roll back that transaction independently.
- Resume the original transaction afterwards.

Example:

```
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void saveAuditLog() {
    // Save audit information
}
```

Suppose:

```
@Transactional
public void placeOrder() {
    saveOrder();
    saveAuditLog();
    throw new RuntimeException();
}
```

If `saveAuditLog()` successfully commits in its independent transaction, its database changes can remain committed even if the outer order transaction later rolls back.

This can be useful for certain audit records, but be careful:

- The inner transaction may commit even when the main business operation fails.
- It often needs another database connection while the outer transaction is suspended.
- Excessive use can exhaust a connection pool.
- It does not make external HTTP calls transactional.

## **7. readOnly = true**

For read-only service methods:

```
@Transactional(readOnly = true)
public List<EmployeeDTO> getEmployees() {
    return repository.findEmployeeDetails();
}
```

This communicates that the transaction is intended for reading.

With Hibernate, Spring may optimize some persistence-context behavior, such as reducing dirty checking work.

But:

`readOnly = true`**&#x20;is generally a hint or optimization, not a universal guarantee that the database will reject every write.**

Use it for genuinely read-only operations.

## **8. Why repeated saveAndFlush() in a loop is inefficient**

Suppose you want to insert 1,000 products.

Bad approach:

```
for (Product product : products) {
    repository.saveAndFlush(product);
}
```

Why is this inefficient?

- Each `saveAndFlush()` forces pending changes to be sent to the database.
- Repeated flushing creates extra database round trips.
- Hibernate loses some opportunity to group and batch SQL statements.

Better:

```
@Transactional
public void saveProducts(List<Product> products) {
    repository.saveAll(products);
}
```

This allows Hibernate to manage flushing more efficiently.

For very large batches, configure JDBC batching and consider periodic flush and clear operations.

Example Hibernate configuration:

```
spring.jpa.properties.hibernate.jdbc.batch_size=50
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true
```

A batch size of 50 is just an example; measure and tune it.

Also, database-generated identity IDs can limit Hibernate's ability to batch inserts in some configurations.

**Remember:** `saveAll()` does not guarantee one SQL INSERT statement containing all rows. Hibernate may still execute multiple inserts, but batching can reduce round trips.

## **9. Optimistic locking with @Version**

This connects directly to the concurrency problems from Part 4.

Imagine a wallet balance is ₹1,000.

Two requests read the same balance.

- Request A reads ₹1,000.
- Request B reads ₹1,000.
- A updates the balance to ₹900.
- B tries to update using its old state.

Without concurrency protection, one update could overwrite the other's change. This is a lost-update problem.

Optimistic locking detects conflicting updates.

### **Entity**

```
@Entity
public class Wallet {

    @Id
    private Long id;

    private BigDecimal balance;

    @Version
    private Long version;
}
```

Suppose the current database row is:

| id | balance | version |
| -- | ------- | ------- |
| 1  | 1000    | 0       |

When Hibernate updates it, the generated SQL is conceptually:

```
UPDATE wallets
SET balance = 900,
    version = 1
WHERE id = 1
  AND version = 0;
```

Notice the `WHERE version = 0`.

What happens if another transaction already updated the row?

The version is now 1, so the old update condition matches zero rows.

Hibernate detects that the row was changed concurrently and raises an optimistic locking failure, typically surfaced as an `OptimisticLockException` or a related Spring persistence exception.

**Optimistic locking example**

**Request A**

Reads version 0

Updates successfully

Version becomes 1

**Request B**

Reads version 0

Tries updating version 0

Conflict detected

The second update cannot overwrite the newer version.

### **When is optimistic locking useful?**

- Many reads, relatively few conflicting writes.
- Profile updates.
- Product information.
- Inventory metadata.
- Records where conflicts are uncommon.

If a conflict happens, the application can reload the latest data and retry or ask the user to resolve the conflict.

## **10. Pessimistic locking with PESSIMISTIC_WRITE**

Optimistic locking detects conflicts when updating.

Pessimistic locking obtains a database lock before modifying the data.

Example:

```
public interface WalletRepository
        extends JpaRepository<Wallet, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT w
        FROM Wallet w
        WHERE w.id = :id
        """)
    Optional<Wallet> findForUpdate(
        @Param("id") Long id
    );
}
```

The generated SQL is typically similar to:

```
SELECT *
FROM wallets
WHERE id = ?
FOR UPDATE;
```

Now another transaction attempting a conflicting lock or update must wait until the lock is released.

Use it inside a transaction:

```
@Transactional
public void debit(Long walletId, BigDecimal amount) {
    Wallet wallet = repository.findForUpdate(walletId)
        .orElseThrow();

    if (wallet.getBalance().compareTo(amount) < 0) {
        throw new IllegalArgumentException(
            "Insufficient balance"
        );
    }

    wallet.setBalance(
        wallet.getBalance().subtract(amount)
    );
}
```

### **Optimistic versus pessimistic locking**

| Feature           | Optimistic             | Pessimistic                                  |
| ----------------- | ---------------------- | -------------------------------------------- |
| Main mechanism    | Version checking       | Database row locking                         |
| Waits for lock?   | Usually no             | May wait                                     |
| Conflict handling | Detects at update time | Coordinates before update                    |
| Useful when       | Conflicts are uncommon | Conflicts are frequent or must be serialized |
| JPA mechanism     | `@Version`             | `PESSIMISTIC_WRITE`                          |

**Remember:** Optimistic locking is not the same as running at PostgreSQL's `SERIALIZABLE` isolation level. They solve related but different concurrency problems.

## **11. HikariCP connection pooling**

Every Java application needs database connections.

Opening a brand-new database connection for every request is expensive.

Instead, applications commonly use a connection pool.

Spring Boot commonly uses HikariCP as its default JDBC connection pool.

### **What is connection pooling?**

Imagine 100 API requests arrive.

Instead of creating 100 database connections, the application maintains a pool of reusable connections.

**HikariCP connection pool**

**Spring Boot application**

Multiple incoming requests

**HikariCP pool**

Connection 1

Connection 2

Connection 3

Connection 4

Connection 5

Connection 6

**PostgreSQL**

A request borrows a connection from the pool, uses it, and returns it to the pool.

The connection is usually not physically closed when the request completes.

### **Example configuration**

```
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
```

Meaning:

- `maximum-pool-size`: maximum number of pool connections.
- `minimum-idle`: desired number of idle connections.
- `connection-timeout`: how long a request waits to obtain a connection before timing out.

These are example settings, not universal recommendations.

## **12. Why shouldn't you increase the pool size blindly?**

Suppose your database can efficiently handle 50 active connections for your workload.

If you configure 500 connections, you do not automatically get 10 times the performance.

More concurrent connections can create:

- More CPU contention.
- More memory usage.
- More lock contention.
- More context switching.
- More database workload.
- Worse latency.

Also consider all application instances.

For example:

```
5 application instances × 20 connections each
= 100 possible database connections
```

Your database sees the total, not just the pool size of one application instance.

**Important:** A connection pool cannot fix a slow SQL query. First optimize the query and database workload.

## **13. Connection lifecycle**

A typical database connection lifecycle is:

1. Application requests a connection.
2. HikariCP provides an available connection.
3. Application executes SQL.
4. Transaction commits or rolls back.
5. Application returns the connection to the pool.
6. Another request can reuse it.

If a transaction takes 30 seconds, the connection may remain occupied for much of that time.

This is another reason to keep transactions short.

## **14. Database schema migrations**

Imagine your application has a users table.

Initially:

```
CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    name TEXT
);
```

Later, you want to add an email column.

```
ALTER TABLE users
ADD COLUMN email TEXT;
```

Then you want to make email unique.

```
CREATE UNIQUE INDEX idx_users_email
ON users(email);
```

How do you ensure these schema changes happen consistently across:

- Developer machines.
- Testing environments.
- Staging.
- Production?

This is where schema migration tools help.

Two popular tools are:

- Flyway.
- Liquibase.

## **15. Flyway**

Flyway manages database changes using versioned migration files.

Example project structure:

```
src/main/resources/
    db/
      migration/
        V1__create_users.sql
        V2__add_email_column.sql
        V3__create_email_index.sql
```

`V1__create_users.sql`:

```
CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL
);
```

`V2__add_email_column.sql`:

```
ALTER TABLE users
ADD COLUMN email TEXT;
```

`V3__create_email_index.sql`:

```
CREATE UNIQUE INDEX idx_users_email
ON users(email)
WHERE email IS NOT NULL;
```

When Flyway runs, it checks which migrations have already been applied and executes pending migrations in order.

It maintains a schema history table, commonly named:

```
flyway_schema_history
```

This helps track which migration versions have been applied.

### **Why is this useful?**

Instead of manually changing the database in every environment, you version-control the changes.

Every environment can apply the same migration history.

## **16. Liquibase**

Liquibase also manages schema changes.

It uses change logs, which can be written in:

- XML.
- YAML.
- JSON.
- SQL.

Example YAML-style changeset:

```
databaseChangeLog:
  - changeSet:
      id: 1
      author: developer
      changes:
        - createTable:
            tableName: users
            columns:
              - column:
                  name: id
                  type: BIGINT
                  constraints:
                    primaryKey: true
              - column:
                  name: name
                  type: VARCHAR(100)
                  constraints:
                    nullable: false
```

Liquibase tracks applied changesets in its database history tables.

## **17. Flyway versus Liquibase**

| Flyway                             | Liquibase                           |
| ---------------------------------- | ----------------------------------- |
| Popular SQL-first workflow         | Supports multiple changelog formats |
| Versioned migration files          | Changesets                          |
| Straightforward migration workflow | More descriptive change management  |
| SQL migrations are common          | XML, YAML, JSON and SQL supported   |

Both help manage database schema changes in a controlled, repeatable way.

### **Production migration best practices**

1. Keep migrations in version control.
2. Don't edit migrations that have already been applied in shared environments.
3. Test migrations against realistic data.
4. Back up important production data.
5. Be careful with operations that lock or rewrite large tables.
6. Plan backward-compatible changes for rolling deployments.

For example, adding a new non-null column to a very large production table may require a staged migration:

1. Add the column as nullable.
2. Deploy application code that writes the new value.
3. Backfill old rows in batches.
4. Verify all rows have values.
5. Add the NOT NULL constraint.

This avoids making a risky schema change in one step.

# **Part 6 problem-solving and interview questions**

Let's answer all ten questions from your syllabus.

## **1. What is the N+1 query problem? Demonstrate it and fix it.**

**Problem:** One query retrieves N parent records, then Hibernate executes another query for each parent to retrieve a related record.

Example:

```
List<Employee> employees = repository.findAll();

for (Employee e : employees) {
    System.out.println(e.getDepartment().getName());
}
```

For 100 employees, this could execute 101 queries.

**Fix:** Fetch the relationship using `JOIN FETCH`:

```
@Query("""
    SELECT e
    FROM Employee e
    JOIN FETCH e.department
    """)
List<Employee> findAllWithDepartment();
```

Other options include `@EntityGraph`, batch fetching and DTO projections.

## **2. What is the difference between JPA and Hibernate?**

- JPA is a Java persistence specification that defines APIs and behavior.
- Hibernate is an ORM framework that implements JPA and generates SQL.
- Spring Data JPA provides repository abstractions on top of JPA.

## **3. Why is JOIN FETCH dangerous with collection pagination?**

A collection join produces multiple SQL rows for one parent.

Applying `LIMIT` to those joined rows does not necessarily give the required number of distinct parents.

Hibernate may retrieve too many rows and paginate in memory.

**Fix:** First fetch a page of parent IDs, then fetch their associated collections in a second query.

## **4. How do Page and Slice differ?**

- `Page` provides total element count and total pages, so it may execute an additional `COUNT(*)`.
- `Slice` provides content and whether another slice exists, without requiring the total count.

Use `Slice` when you do not need the total count.

## **5. What happens if a checked exception is thrown inside @Transactional?**

By default, Spring rolls back for unchecked exceptions such as `RuntimeException`, but not for checked exceptions.

Use:

```
@Transactional(rollbackFor = Exception.class)
```

when checked exceptions should also trigger rollback.

## **6. What is the self-invocation problem?**

When one method calls another transactional method inside the same object, the call bypasses Spring's normal transaction proxy.

Therefore, the transactional annotation on the internally called method may not be applied.

**Fix:** Move the transactional method to another Spring-managed bean and call it through that bean.

## **7. Compare optimistic and pessimistic locking.**

- Optimistic locking uses a version field to detect conflicting updates.
- Pessimistic locking obtains database locks to coordinate concurrent operations before they update the row.

Use optimistic locking when conflicts are uncommon. Use pessimistic locking when conflicting operations need to be serialized.

## **8. How does @Version prevent lost updates?**

Suppose a row has:

```
balance = 1000
version = 0
```

Hibernate executes an update similar to:

```
UPDATE wallets
SET balance = 900,
    version = 1
WHERE id = 1
  AND version = 0;
```

If another transaction has already changed the version to 1, this update affects zero rows.

Hibernate detects the conflict rather than silently overwriting the newer data.

## **9. What is HikariCP and why shouldn't the pool size be increased blindly?**

HikariCP is a JDBC connection pool.

It reuses database connections instead of opening a new connection for every request.

Increasing the pool size too much can increase database contention and resource usage.

A slow query needs to be optimized; more connections do not automatically make it faster.

## **10. How do Flyway and Liquibase manage schema changes?**

They store database changes as version-controlled migrations or changesets.

They track which changes have already been applied and execute pending changes in order.

This makes schema changes repeatable across development, testing and production environments.

# **Part 6 practical exercises**

Try these in a Java + Spring Boot + PostgreSQL project.

**Part 6 exercise tracker**

0/23 completed

Create a Spring Boot project connected to PostgreSQL using Spring Data JPA.

Create a User entity and map it to a users table.

Create a JpaRepository and implement basic CRUD operations.

Inspect the SQL generated by Hibernate when saving and retrieving users.

Implement a parameterized JDBC query using PreparedStatement.

Implement a Spring Data JPA query using a named JPQL parameter.

Demonstrate why string-concatenated SQL is unsafe and replace it with parameterized SQL.

Create Employee and Department entities with a many-to-one relationship.

Reproduce the N+1 query problem and inspect the generated SQL.

Fix N+1 using JOIN FETCH.

Try @EntityGraph and @BatchSize for the same relationship.

Create an EmployeeDTO projection that retrieves only employee and department names.

Implement pagination using Pageable and compare Page with Slice.

Demonstrate the collection JOIN FETCH pagination problem.

Implement the two-query approach using parent IDs and then fetch their collections.

Disable OSIV and return DTOs from a transactional service.

Implement a money-transfer method using @Transactional.

Test rollback behavior for RuntimeException and checked Exception.

Test REQUIRED and REQUIRES_NEW propagation using separate Spring-managed beans.

Implement optimistic locking using @Version.

Implement pessimistic locking using PESSIMISTIC_WRITE.

Configure HikariCP and inspect connection-pool behavior.

Create Flyway migration files for creating a table and adding a column.

Reset checklist

# **Part 6 final revision sheet**

These are the most important concepts to remember from the entire Java–SQL integration section.

| Concept             | Remember                                                   |
| ------------------- | ---------------------------------------------------------- |
| ORM                 | Maps Java objects to relational database records           |
| JDBC                | Java API for database connectivity                         |
| JPA                 | Persistence specification                                  |
| Hibernate           | ORM framework and JPA implementation                       |
| Spring Data JPA     | Repository abstraction                                     |
| `JdbcClient`        | Spring API for executing SQL directly                      |
| `PreparedStatement` | Parameterized SQL execution                                |
| SQL injection       | Malicious input changes the meaning of SQL                 |
| Lazy loading        | Loads related data when accessed                           |
| Eager loading       | Requests related data eagerly                              |
| N+1                 | One parent query plus many association queries             |
| `JOIN FETCH`        | Fetches an association through JPQL                        |
| `@EntityGraph`      | Defines an entity fetch plan                               |
| `@BatchSize`        | Fetches lazy associations in batches                       |
| DTO projection      | Retrieves only the required data                           |
| `Page`              | Includes total count and page information                  |
| `Slice`             | Includes content and whether more data exists              |
| OSIV                | Keeps the persistence context open through the web request |
| `@Transactional`    | Defines a transaction boundary                             |
| Self-invocation     | Internal method call bypasses the normal transaction proxy |
| `rollbackFor`       | Specifies additional exceptions that trigger rollback      |
| `REQUIRED`          | Joins an existing transaction or creates one               |
| `REQUIRES_NEW`      | Suspends the existing transaction and starts another       |
| `@Version`          | Enables optimistic locking                                 |
| `PESSIMISTIC_WRITE` | Requests a pessimistic database lock                       |
| HikariCP            | JDBC connection pool                                       |
| Flyway              | Versioned database migrations                              |
| Liquibase           | Database changesets and migration management               |

## **Common mistakes to avoid**

1. Thinking JPA and Hibernate are the same thing.
2. Assuming Hibernate eliminates the need to understand SQL.
3. Using string concatenation for untrusted SQL input.
4. Setting every relationship to EAGER to avoid lazy-loading errors.
5. Ignoring N+1 queries.
6. Using collection `JOIN FETCH` with pagination without checking the execution behavior.
7. Returning managed entities directly from API controllers when DTOs would be more appropriate.
8. Assuming `readOnly = true` makes writes impossible.
9. Assuming checked exceptions automatically cause transaction rollback.
10. Calling transactional methods through self-invocation and expecting the proxy to intercept them.
11. Using `saveAndFlush()` repeatedly inside a loop.
12. Increasing HikariCP pool size without measuring database capacity.
13. Assuming `@Version` and pessimistic locking solve exactly the same problem.
14. Editing already-applied production migrations casually.

# **SQL preparation — all six parts completed**

# **Your SQL roadmap**

Six completed learning sections

**Part 1**

SQL foundations, filtering and NULL logic

Completed

**Part 2**

Joins, aggregation, subqueries and CTEs

Completed

**Part 3**

Window functions and advanced SQL problem-solving

Completed

**Part 4**

Transactional SQL, concurrency and schema design

Completed

**Part 5**

Performance, indexing and query optimization

Completed

**Part 6**

SQL in Java, Spring Boot, JPA and Hibernate

Completed

## **What should you do now?**

I recommend a practical SQL + Java backend project to connect all six parts.

Recommended capstone

# **E-commerce Order and Payment Backend**

Build a backend using Java, Spring Boot and PostgreSQL.

**Core features**

- User and product management.
- Shopping cart and order creation.
- Inventory reservation.
- Idempotent payment handling.
- Transactional wallet/ledger operations.
- Order history with keyset pagination.
- Admin reports using aggregation and window functions.
- Optimized indexes and query plans.
- Hibernate relationships and DTO projections.
- Flyway database migrations.

**Technologies**

`Java` · `Spring Boot` · `PostgreSQL` · `Spring Data JPA` · `Hibernate` · `Flyway` · `HikariCP` · `Docker`

**One important recommendation:** Don't just reread all six parts. Write queries from scratch, run them in PostgreSQL, inspect execution plans, and then implement the same operations through Java. That will turn your SQL knowledge into practical backend engineering skill.

Your next natural step is to start building the Spring Boot + PostgreSQL project, one feature at a time.