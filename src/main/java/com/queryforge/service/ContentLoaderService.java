package com.queryforge.service;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.queryforge.model.Chapter;
import com.queryforge.model.Contest;
import com.queryforge.model.SqlProblem;
import com.queryforge.model.TheorySection;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads all course content into memory at startup:
 * 1. Verbatim SQL theory markdown directly from Reports/Chapter 1.md .. Chapter 6.md
 *    (split cleanly at topic headings WITHOUT modifying a single character of the text).
 * 2. Practice & interview SQL problems from src/main/resources/content/ch1..ch7_problems.json.
 * 3. Timed SQL Contests from src/main/resources/content/contests.json.
 * 4. Full syllabus markdown from Reports/SQL syllabus.md.
 */
public class ContentLoaderService {
    private final Gson gson = new Gson();
    private final List<Chapter> chapters = new ArrayList<>();
    private final Map<String, Chapter> chapterById = new LinkedHashMap<>();
    private final Map<String, TheorySection> sectionById = new LinkedHashMap<>();
    private final Map<String, SqlProblem> problemById = new LinkedHashMap<>();
    private final List<Contest> contests = new ArrayList<>();
    private final Map<String, Contest> contestById = new LinkedHashMap<>();
    private String syllabusMarkdown = "";

    public void loadAllContent() throws IOException {
        chapters.clear();
        chapterById.clear();
        sectionById.clear();
        problemById.clear();
        contests.clear();
        contestById.clear();

        // Load syllabus verbatim if present
        Path syllabusPath = resolveReportFile("SQL syllabus.md");
        if (Files.exists(syllabusPath)) {
            this.syllabusMarkdown = Files.readString(syllabusPath, StandardCharsets.UTF_8);
        }

        // Define the 7 chapters
        Chapter ch1 = new Chapter("ch1", 1,
                "Chapter 1: SQL Foundations, Filtering & NULL Logic",
                "Command families, logical evaluation order, filtering, dates, strings, and three-valued NULL logic.",
                "Essential Foundation");
        loadVerbatimSections(ch1, "Chapter 1.md", List.of(
                new SectionSpec("ch1-s0", "1.0", "1.0 Introduction & Practice Database", null),
                new SectionSpec("ch1-s1", "1.1", "1.1 SQL Command Families & Evaluation Order", "# **Topic 1.1"),
                new SectionSpec("ch1-s2", "1.2", "1.2 Filtering, Conditions, Dates & Strings", "# **Topic 1.2"),
                new SectionSpec("ch1-s3", "1.3", "1.3 NULL Values & Three-Valued Logic", "# **Topic 1.3"),
                new SectionSpec("ch1-s4", "1.4", "1.4 Worked Solutions, Mistakes & Practice Notes", "# **Part 2 of the foundation")
        ));
        loadProblemsIntoChapter(ch1, "content/ch1_problems.json");

        Chapter ch2 = new Chapter("ch2", 2,
                "Chapter 2: Joins, Aggregation, Set Operations & CTEs",
                "Inner/Outer/Self/Anti joins, GROUP BY/HAVING, relational division, UNION/INTERSECT/EXCEPT, subqueries and CTEs.",
                "Very High Importance");
        loadVerbatimSections(ch2, "Chapter 2.md", List.of(
                new SectionSpec("ch2-s0", "2.0", "2.0 Overview & Practice Database", null),
                new SectionSpec("ch2-s1", "2.1", "2.1 Joins & Anti-Join Patterns", "# **Topic 2.1"),
                new SectionSpec("ch2-s2", "2.2", "2.2 Grouping, Aggregation & Relational Division", "# **Topic 2.2"),
                new SectionSpec("ch2-s3", "2.3", "2.3 Set Operations (UNION, INTERSECT, EXCEPT)", "# **Topic 2.3"),
                new SectionSpec("ch2-s4", "2.4", "2.4 Subqueries & Common Table Expressions (CTEs)", "# **Topic 2.4"),
                new SectionSpec("ch2-s5", "2.5", "2.5 Worked Solutions, Mistakes & Revision Sheet", "# **Part 2 problem-solving questions**")
        ));
        loadProblemsIntoChapter(ch2, "content/ch2_problems.json");

        Chapter ch3 = new Chapter("ch3", 3,
                "Chapter 3: Window Functions & Advanced Analytical SQL",
                "OVER/PARTITION BY/frame clauses, ROW_NUMBER/RANK/DENSE_RANK, LAG/LEAD, Gaps & Islands, retention and streaks.",
                "Top FAANG Pattern");
        loadVerbatimSections(ch3, "Chapter 3.md", List.of(
                new SectionSpec("ch3-s0", "3.0", "3.0 Overview & Practice Tables", null),
                new SectionSpec("ch3-s1", "3.1", "3.1 Window-Function Fundamentals & Frames", "# **Topic 3.1"),
                new SectionSpec("ch3-s2", "3.2", "3.2 Ranking, Top-N per Group & Deduplication", "# **Topic 3.2"),
                new SectionSpec("ch3-s3", "3.3", "3.3 Offset & Boundary Window Functions", "# **Topic 3.3"),
                new SectionSpec("ch3-s4", "3.4", "3.4 Advanced SQL Interview Patterns", "# **Topic 3.4"),
                new SectionSpec("ch3-s5", "3.5", "3.5 Worked Solutions, Mistakes & Revision Sheet", "# **Part 3 — Solve all 13")
        ));
        loadProblemsIntoChapter(ch3, "content/ch3_problems.json");

        Chapter ch4 = new Chapter("ch4", 4,
                "Chapter 4: Transactional SQL, Concurrency & Schema Design",
                "Atomic upserts (ON CONFLICT), DML RETURNING, row-level locking, production schema design, and PostgreSQL vs MySQL.",
                "Production Backend");
        loadVerbatimSections(ch4, "Chapter 4.md", List.of(
                new SectionSpec("ch4-s1", "4.1", "4.1 Atomic Upserts, DML RETURNING & Bulk Ops", null),
                new SectionSpec("ch4-s2", "4.2", "4.2 Row-Level Locking & Concurrency Patterns", "# **4.2 Row-level locking"),
                new SectionSpec("ch4-s3", "4.3", "4.3 Production Schema Design & Feature SQL", "# **4.3 Production schema design"),
                new SectionSpec("ch4-s4", "4.4", "4.4 PostgreSQL vs MySQL InnoDB Differences", "# **4.4 PostgreSQL versus MySQL"),
                new SectionSpec("ch4-s5", "4.5", "4.5 Worked Solutions, Exercises & Revision Sheet", "# **Part 4 problem-solving questions")
        ));
        loadProblemsIntoChapter(ch4, "content/ch4_problems.json");

        Chapter ch5 = new Chapter("ch5", 5,
                "Chapter 5: SQL Performance, Indexing & Query Optimization",
                "SARGable predicates, composite/covering/partial indexes, EXPLAIN plans, join algorithms, keyset pagination and partitioning.",
                "SDE-2 / Scale Focus");
        loadVerbatimSections(ch5, "Chapter 5.md", List.of(
                new SectionSpec("ch5-s1", "5.1", "5.1 SARGable Predicates & Index-Friendly Queries", null),
                new SectionSpec("ch5-s2", "5.2", "5.2 Composite, Covering & Partial Indexes", "# **5.2 Composite, covering"),
                new SectionSpec("ch5-s3", "5.3", "5.3 Reading EXPLAIN & Physical Query Plans", "# **5.3 Reading EXPLAIN"),
                new SectionSpec("ch5-s4", "5.4", "5.4 Keyset Pagination vs OFFSET Pagination", "# **5.4 Keyset pagination"),
                new SectionSpec("ch5-s5", "5.5", "5.5 Partitioning, Materialized Views & Profiling", "# **5.5 Partitioning, materialized"),
                new SectionSpec("ch5-s6", "5.6", "5.6 Worked Solutions, Exercises & Revision Sheet", "# **Part 5 problem-solving questions")
        ));
        loadProblemsIntoChapter(ch5, "content/ch5_problems.json");

        Chapter ch6 = new Chapter("ch6", 6,
                "Chapter 6: SQL in Java, JDBC, JPA & Hibernate",
                "ORM-to-SQL mental model, PreparedStatements & SQL injection, N+1 fixes, DTO projections, pagination, locking and HikariCP.",
                "Java Backend SQL");
        loadVerbatimSections(ch6, "Chapter 6.md", List.of(
                new SectionSpec("ch6-s1", "6.1", "6.1 ORM-to-SQL Mental Model & Security", null),
                new SectionSpec("ch6-s2", "6.2", "6.2 The N+1 Query Problem & Production Fixes", "# **6.2 The N+1 query problem"),
                new SectionSpec("ch6-s3", "6.3", "6.3 Hibernate Pagination, Scrolling & OSIV", "# **6.3 Hibernate pagination"),
                new SectionSpec("ch6-s4", "6.4", "6.4 Transactions, Locking, Pools & Migrations", "# **6.4 Transactions, locking"),
                new SectionSpec("ch6-s5", "6.5", "6.5 Interview Questions, Exercises & Roadmap", "# **Part 6 problem-solving and interview")
        ));
        loadProblemsIntoChapter(ch6, "content/ch6_problems.json");

        Chapter ch7 = new Chapter("ch7", 7,
                "Chapter 7: Company-Tagged SWE Placement & OA Question Bank",
                "35 real SWE/SDE interview & OA SQL questions asked at FAANG, MAANG, FinTech & India High-Tech companies (Hyderabad, Bangalore, Mumbai).",
                "40–50 LPA Placement Bank");
        loadProblemsIntoChapter(ch7, "content/ch7_problems.json");

        List<Chapter> allChapters = List.of(ch1, ch2, ch3, ch4, ch5, ch6, ch7);
        for (Chapter ch : allChapters) {
            chapters.add(ch);
            chapterById.put(ch.getId(), ch);
            for (TheorySection sec : ch.getSections()) {
                sectionById.put(sec.getId(), sec);
            }
            for (SqlProblem p : ch.getProblems()) {
                problemById.put(p.getId(), p);
            }
        }

        // Load Contests
        loadContests("content/contests.json");

        System.out.println("[Content] Loaded " + chapters.size() + " chapters, "
                + sectionById.size() + " verbatim theory sections, "
                + problemById.size() + " executable SQL problems, and "
                + contests.size() + " timed contests.");
    }

    /**
     * Splits a chapter markdown file into exact verbatim slices based on heading markers.
     * Concatenating all sections reproduces 100% of the original markdown without changing a single character.
     */
    private void loadVerbatimSections(Chapter chapter, String fileName, List<SectionSpec> specs) throws IOException {
        Path filePath = resolveReportFile(fileName);
        if (!Files.exists(filePath)) {
            System.err.println("[Content] Warning: Markdown file not found: " + filePath);
            return;
        }

        String fullText = Files.readString(filePath, StandardCharsets.UTF_8);
        int[] offsets = new int[specs.size()];
        offsets[0] = 0;

        for (int i = 1; i < specs.size(); i++) {
            String marker = specs.get(i).startMarker;
            int idx = fullText.indexOf(marker, offsets[i - 1]);
            if (idx < 0) {
                throw new IOException("Could not find heading marker '" + marker + "' in " + fileName);
            }
            offsets[i] = idx;
        }

        for (int i = 0; i < specs.size(); i++) {
            int start = offsets[i];
            int end = (i + 1 < specs.size()) ? offsets[i + 1] : fullText.length();
            String slice = fullText.substring(start, end);
            SectionSpec spec = specs.get(i);
            TheorySection section = new TheorySection(
                    spec.id, chapter.getId(), spec.code, spec.title, slice, i + 1);
            chapter.getSections().add(section);
        }
    }

    private void loadProblemsIntoChapter(Chapter chapter, String resourcePath) throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("[Content] Warning: Problem file not found on classpath: " + resourcePath);
                return;
            }
            Type listType = new TypeToken<List<SqlProblem>>() {}.getType();
            List<SqlProblem> loaded = gson.fromJson(new InputStreamReader(is, StandardCharsets.UTF_8), listType);
            if (loaded != null) {
                int order = 1;
                for (SqlProblem p : loaded) {
                    p.setChapterId(chapter.getId());
                    p.setOrderIndex(order++);
                    chapter.getProblems().add(p);
                }
            }
        }
    }

    private void loadContests(String resourcePath) throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("[Content] Warning: Contest file not found on classpath: " + resourcePath);
                return;
            }
            Type listType = new TypeToken<List<Contest>>() {}.getType();
            List<Contest> loaded = gson.fromJson(new InputStreamReader(is, StandardCharsets.UTF_8), listType);
            if (loaded != null) {
                for (Contest c : loaded) {
                    contests.add(c);
                    contestById.put(c.getId(), c);
                }
            }
        }
    }

    private Path resolveReportFile(String fileName) {
        Path direct = Paths.get("Reports", fileName);
        if (Files.exists(direct)) {
            return direct;
        }
        return Paths.get(System.getProperty("user.dir"), "Reports", fileName);
    }

    public List<Chapter> getChapters() {
        return Collections.unmodifiableList(chapters);
    }

    public Chapter getChapterById(String id) {
        return chapterById.get(id);
    }

    public TheorySection getSectionById(String id) {
        return sectionById.get(id);
    }

    public SqlProblem getProblemById(String id) {
        return problemById.get(id);
    }

    public List<SqlProblem> getAllProblems() {
        return new ArrayList<>(problemById.values());
    }

    public List<Contest> getContests() {
        return Collections.unmodifiableList(contests);
    }

    public Contest getContestById(String id) {
        return contestById.get(id);
    }

    public String getSyllabusMarkdown() {
        return syllabusMarkdown;
    }

    private static class SectionSpec {
        final String id;
        final String code;
        final String title;
        final String startMarker;

        SectionSpec(String id, String code, String title, String startMarker) {
            this.id = id;
            this.code = code;
            this.title = title;
            this.startMarker = startMarker;
        }
    }
}
