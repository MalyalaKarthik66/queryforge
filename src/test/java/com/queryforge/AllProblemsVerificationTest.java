package com.queryforge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.queryforge.config.DatabaseConfig;
import com.queryforge.config.DatabaseConnectionManager;
import com.queryforge.model.Contest;
import com.queryforge.model.ExecutionResult;
import com.queryforge.model.SqlProblem;
import com.queryforge.model.TestCase;
import com.queryforge.service.ContentLoaderService;
import com.queryforge.service.SqlSandboxService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies every single SQL problem, reference query, test case, chapter markdown split,
 * and contest mapping against a genuine PostgreSQL database instance.
 */
public class AllProblemsVerificationTest {
    private static DatabaseConnectionManager dbManager;
    private static SqlSandboxService sandbox;

    @BeforeAll
    static void setUp() throws Exception {
        DatabaseConfig config = new DatabaseConfig();
        dbManager = new DatabaseConnectionManager(config);
        dbManager.initialize();
        sandbox = new SqlSandboxService(dbManager);
    }

    @AfterAll
    static void tearDown() {
        if (dbManager != null) {
            dbManager.shutdown();
        }
    }

    @Test
    void verifyAllChaptersProblemsAndContests() throws Exception {
        Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        Type listType = new TypeToken<List<SqlProblem>>() {}.getType();
        Path contentDir = Paths.get("src", "main", "resources", "content");

        List<String> files = List.of(
                "ch1_problems.json", "ch2_problems.json", "ch3_problems.json",
                "ch4_problems.json", "ch5_problems.json", "ch6_problems.json",
                "ch7_problems.json"
        );

        int totalProblems = 0;
        int totalTestCases = 0;
        List<String> failures = new ArrayList<>();

        for (String fileName : files) {
            Path jsonPath = contentDir.resolve(fileName);
            assertTrue(Files.exists(jsonPath), "Missing JSON file: " + jsonPath);
            String json = Files.readString(jsonPath, StandardCharsets.UTF_8);
            List<SqlProblem> problems = gson.fromJson(json, listType);
            boolean modified = false;

            for (SqlProblem p : problems) {
                totalProblems++;
                for (TestCase tc : p.getTestCases()) {
                    totalTestCases++;
                    if (tc.getExpectedColumns() == null || tc.getExpectedColumns().isEmpty()) {
                        try {
                            SqlSandboxService.QueryTable qt = sandbox.executeRawInSandbox(
                                    p.getSchemaSql(), tc.getSeedSql(), p.getReferenceSql(),
                                    p.isAllowDml(), tc.getVerifySql());
                            tc.setExpectedColumns(qt.getColumns());
                            tc.setExpectedRows(qt.getRows());
                            modified = true;
                        } catch (Exception e) {
                            failures.add(p.getId() + " [hydrate TC " + tc.getIndex() + "]: " + e.getMessage());
                        }
                    }
                }
            }

            if (modified) {
                Files.writeString(jsonPath, gson.toJson(problems), StandardCharsets.UTF_8);
            }

            // Now verify every problem passes 100% through SqlSandboxService.evaluate()
            for (SqlProblem p : problems) {
                ExecutionResult res = sandbox.evaluate(p, p.getReferenceSql(), true);
                if (!"ACCEPTED".equals(res.getVerdict())) {
                    failures.add(p.getId() + " (" + p.getTitle() + ") -> "
                            + res.getVerdict() + " [" + res.getPassedTests() + "/" + res.getTotalTests()
                            + "] err=" + res.getErrorMessage());
                }
            }
        }

        // Verify ContentLoaderService splits all 6 markdown chapters verbatim without losing a character
        ContentLoaderService loader = new ContentLoaderService();
        loader.loadAllContent();
        assertEquals(7, loader.getChapters().size(), "Expected 7 chapters");
        assertEquals(14, loader.getContests().size(), "Expected 14 contests");

        // Verify verbatim integrity of Chapters 1-6
        for (int i = 1; i <= 6; i++) {
            String original = Files.readString(Paths.get("Reports", "Chapter " + i + ".md"), StandardCharsets.UTF_8);
            StringBuilder reconstructed = new StringBuilder();
            loader.getChapterById("ch" + i).getSections().forEach(s -> reconstructed.append(s.getMarkdownContent()));
            assertEquals(original, reconstructed.toString(),
                    "Chapter " + i + " markdown sections must concatenate 100% verbatim to original file!");
        }

        // Verify every problem's sectionId exists and every contest's problemIds exist
        for (SqlProblem p : loader.getAllProblems()) {
            assertNotNull(loader.getSectionById(p.getSectionId()),
                    "Broken sectionId on problem " + p.getId() + ": " + p.getSectionId());
        }
        for (Contest c : loader.getContests()) {
            for (String pid : c.getProblemIds()) {
                assertNotNull(loader.getProblemById(pid),
                        "Broken problemId in contest " + c.getId() + ": " + pid);
            }
        }

        System.out.println("Verified " + totalProblems + " SQL problems across " + totalTestCases
                + " PostgreSQL test cases + 6 verbatim chapters + 14 contests!");
        assertTrue(failures.isEmpty(), "SQL verification failures:\n" + String.join("\n", failures));
    }
}
