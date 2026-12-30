# QueryForge — Master SQL. Crack the Interview.

A local-first, dark-mode SQL interview preparation platform built with **Core Java 21**, Java's built-in **`HttpServer`**, **JDBC + PostgreSQL**, **Maven**, and pure **HTML / CSS / Vanilla JavaScript** — zero Spring Boot, Hibernate, React, or Node.js!

Designed to be **100% transparent and interview-ready**, so you can clearly walk through every single class, SQL execution flow, and JDBC query in a technical placement interview.

---

## Features

- **7 Structured Chapters**:
  - **Chapters 1–6**: Verbatim SQL theory sections loaded directly from `Reports/Chapter 1.md` – `Chapter 6.md` (with `Mark as Read` persistence), section-wise SQL practice problems, and a 20-problem Chapter Question Bank per chapter.
  - **Chapter 7**: 35 Company-Tagged SWE/SDE Placement & OA SQL questions (Amazon, Google, Meta, Microsoft, JPMorgan, Goldman Sachs, Uber, Stripe, PayPal, Juspay, Flipkart, PhonePe, Razorpay, Walmart, Oracle, Adobe, Intuit, Atlassian, Swiggy, Infosys, HashedIn, Visa, Bloomberg, LinkedIn, TikTok, Snapchat, Wayfair, ChargeBee).
- **287 Real Executable PostgreSQL Problems (574 Test Cases)**:
  - Isolated per-execution PostgreSQL sandboxes (`CREATE SCHEMA qf_sb_<uuid>`, `SET LOCAL search_path`, `SET LOCAL statement_timeout = '3000ms'`, guaranteed `ROLLBACK`).
  - Supports both read-only queries (`SELECT`, `WITH`, `FOR UPDATE`) and controlled PostgreSQL DML exercises (`INSERT ... ON CONFLICT ... RETURNING`, `UPDATE ... RETURNING`, `DELETE ... RETURNING`, `FOR UPDATE SKIP LOCKED`).
- **14 Timed Contests (30–40 mins each)**:
  - Chapter Mastery Contests (Ch 1–6), Grand Test I (Ch 1–3), Grand Test II (Ch 4–6), and 6 FAANG / FinTech / India High-Tech Placement OA Mocks.
  - Every contest problem displays a clickable **Related Topic Box** linking straight to its chapter section!
- **30-Day SQL Study Timetable**:
  - Completes all 7 chapters and 14 contests by **Day 26**, reserving **Days 27–30** for final revision.
  - Automatically ticks completed chapters/contests and persists your plan start date in PostgreSQL.
- **Persistent Progress Across Restarts**:
  - All solved ticks, saved SQL, read sections, submissions, contest attempts, and timetable dates persist in PostgreSQL (`qf_app` schema).

---

## Quick Start

```powershell
# Start QueryForge (opens on http://localhost:8080)
.\start.ps1

# Stop QueryForge cleanly (all progress remains saved in PostgreSQL)
.\stop.ps1

# Run full automated test suite (verifies all 287 problems in PostgreSQL!)
mvn test
```

### PostgreSQL Setup Options
1. **Zero-Config Default**: Simply run `.\start.ps1`. If no external PostgreSQL is running on `localhost:5432`, QueryForge automatically launches a genuine local PostgreSQL server persisted on disk in `./data/pgdata`.
2. **External / Docker PostgreSQL**: Run `docker compose up -d` (or point `src/main/resources/db.properties` at your own PostgreSQL server on port 5432). QueryForge connects automatically via standard JDBC `DriverManager.getConnection(...)`.

---

## Architecture Walkthrough (Interview Reference)

| Package | Key Classes | Core Java Concepts Demonstrated |
|---|---|---|
| `com.queryforge.config` | `DatabaseConfig`, `DatabaseConnectionManager`, `SchemaInitializer`, `EmbeddedPostgresStarter` | Properties config, JDBC `DriverManager`, schema isolation (`qf_app`) |
| `com.queryforge.model` | `CourseItem` (abstract), `TheorySection`, `SqlProblem`, `TestCase`, `Chapter`, `Contest`, `Submission` | Encapsulation, Inheritance (`extends CourseItem`), Polymorphism (`getItemType()`), Collections |
| `com.queryforge.dao` | `ProgressRepository`, `SubmissionRepository` (interfaces), `JdbcProgressDao`, `JdbcSubmissionDao` | Interfaces, `PreparedStatement` (SQL injection prevention), `ON CONFLICT DO UPDATE`, `RETURNING`, try-with-resources |
| `com.queryforge.service` | `ContentLoaderService`, `SqlSandboxService`, `SqlSafetyValidator`, `ResultComparator`, `TimetableService` | Isolated PostgreSQL transaction sandboxing, regex/lexer SQL safety validation, `BigDecimal` numeric comparison |
| `com.queryforge.web` | `BaseHttpHandler` (abstract), `CourseApiHandler`, `ProblemApiHandler`, `ContestApiHandler`, `ProgressApiHandler`, `StaticFileHandler` | Built-in `com.sun.net.httpserver.HttpServer`, centralized exception handling, REST JSON APIs |
| `com.queryforge` | `Main` | Constructor wiring, multithreading (`Executors.newFixedThreadPool(8)`), JVM shutdown hook |
