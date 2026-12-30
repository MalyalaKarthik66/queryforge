package com.queryforge.web;

import com.google.gson.JsonObject;
import com.queryforge.dao.ProgressRepository;
import com.queryforge.dao.SubmissionRepository;
import com.queryforge.model.Contest;
import com.queryforge.model.ExecutionResult;
import com.queryforge.model.SqlProblem;
import com.queryforge.model.Submission;
import com.queryforge.model.TestCase;
import com.queryforge.service.ContentLoaderService;
import com.queryforge.service.SqlSandboxService;
import com.sun.net.httpserver.HttpExchange;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Handles SQL problem browsing, inspection, live sandbox execution (/run),
 * judged submission (/submit), and per-problem submission history.
 *
 * - GET  /api/problems
 * - GET  /api/problems/{problemId}
 * - POST /api/problems/{problemId}/run
 * - POST /api/problems/{problemId}/submit
 * - GET  /api/problems/{problemId}/submissions
 */
public class ProblemApiHandler extends BaseHttpHandler {
    private final ContentLoaderService contentLoader;
    private final SqlSandboxService sandboxService;
    private final ProgressRepository progressDao;
    private final SubmissionRepository submissionDao;

    public ProblemApiHandler(ContentLoaderService contentLoader,
                             SqlSandboxService sandboxService,
                             ProgressRepository progressDao,
                             SubmissionRepository submissionDao) {
        this.contentLoader = contentLoader;
        this.sandboxService = sandboxService;
        this.progressDao = progressDao;
        this.submissionDao = submissionDao;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String[] parts = pathParts(exchange);

        // GET /api/problems
        if ("GET".equalsIgnoreCase(method) && parts.length == 2 && "problems".equals(parts[1])) {
            handleListProblems(exchange);
            return;
        }

        // GET /api/problems/{id}
        if ("GET".equalsIgnoreCase(method) && parts.length == 3 && "problems".equals(parts[1])) {
            handleGetProblem(exchange, parts[2]);
            return;
        }

        // POST /api/problems/{id}/run
        if ("POST".equalsIgnoreCase(method) && parts.length == 4
                && "problems".equals(parts[1]) && "run".equals(parts[3])) {
            handleExecute(exchange, parts[2], false);
            return;
        }

        // POST /api/problems/{id}/submit
        if ("POST".equalsIgnoreCase(method) && parts.length == 4
                && "problems".equals(parts[1]) && "submit".equals(parts[3])) {
            handleExecute(exchange, parts[2], true);
            return;
        }

        // GET /api/problems/{id}/submissions
        if ("GET".equalsIgnoreCase(method) && parts.length == 4
                && "problems".equals(parts[1]) && "submissions".equals(parts[3])) {
            List<Submission> history = submissionDao.getSubmissionsByProblem(parts[2], 30);
            sendJson(exchange, 200, history);
            return;
        }

        sendError(exchange, 404, "Problem API route not found");
    }

    private void handleListProblems(HttpExchange exchange) throws Exception {
        Map<String, String> q = parseQueryParams(exchange);
        String chapterFilter = q.getOrDefault("chapter", "").trim();
        String diffFilter = q.getOrDefault("difficulty", "").trim().toUpperCase(Locale.ROOT);
        String companyFilter = q.getOrDefault("company", "").trim().toLowerCase(Locale.ROOT);
        String statusFilter = q.getOrDefault("status", "").trim().toLowerCase(Locale.ROOT);
        String search = q.getOrDefault("q", "").trim().toLowerCase(Locale.ROOT);

        Set<String> solvedIds = progressDao.getSolvedProblemIds();
        List<Map<String, Object>> results = new ArrayList<>();

        for (SqlProblem p : contentLoader.getAllProblems()) {
            boolean isSolved = solvedIds.contains(p.getId());

            if (!chapterFilter.isEmpty() && !chapterFilter.equals(p.getChapterId())) continue;
            if (!diffFilter.isEmpty() && !diffFilter.equals(p.getDifficulty())) continue;
            if ("solved".equals(statusFilter) && !isSolved) continue;
            if ("unsolved".equals(statusFilter) && isSolved) continue;
            if (!companyFilter.isEmpty()) {
                boolean matchCompany = p.getCompanyTags().stream()
                        .anyMatch(c -> c.toLowerCase(Locale.ROOT).contains(companyFilter));
                if (!matchCompany) continue;
            }
            if (!search.isEmpty()) {
                boolean matchText = p.getTitle().toLowerCase(Locale.ROOT).contains(search)
                        || p.getSectionLabel().toLowerCase(Locale.ROOT).contains(search)
                        || p.getCompanyTags().stream().anyMatch(c -> c.toLowerCase(Locale.ROOT).contains(search))
                        || p.getTopicTags().stream().anyMatch(t -> t.toLowerCase(Locale.ROOT).contains(search));
                if (!matchText) continue;
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("chapterId", p.getChapterId());
            m.put("sectionId", p.getSectionId());
            m.put("sectionLabel", p.getSectionLabel());
            m.put("groupName", p.getGroupName());
            m.put("title", p.getTitle());
            m.put("difficulty", p.getDifficulty());
            m.put("companyTags", p.getCompanyTags());
            m.put("topicTags", p.getTopicTags());
            m.put("solved", isSolved);
            results.add(m);
        }

        sendJson(exchange, 200, results);
    }

    private void handleGetProblem(HttpExchange exchange, String problemId) throws Exception {
        SqlProblem p = contentLoader.getProblemById(problemId);
        if (p == null) {
            sendError(exchange, 404, "Problem not found: " + problemId);
            return;
        }

        Set<String> solvedIds = progressDao.getSolvedProblemIds();
        Map<String, String> savedSqlMap = progressDao.getSavedSqlMap();

        // Inspect actual sample input tables from PostgreSQL using the first visible test case
        List<SqlSandboxService.SampleTable> sampleInputTables = new ArrayList<>();
        List<Map<String, Object>> visibleTestCases = new ArrayList<>();

        for (TestCase tc : p.getTestCases()) {
            if (!tc.isHidden()) {
                if (sampleInputTables.isEmpty()) {
                    sampleInputTables = sandboxService.inspectSampleInputTables(p.getSchemaSql(), tc.getSeedSql());
                }
                Map<String, Object> tcm = new LinkedHashMap<>();
                tcm.put("index", tc.getIndex());
                tcm.put("name", tc.getName());
                tcm.put("expectedColumns", tc.getExpectedColumns());
                tcm.put("expectedRows", tc.getExpectedRows());
                visibleTestCases.add(tcm);
            }
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", p.getId());
        resp.put("chapterId", p.getChapterId());
        resp.put("sectionId", p.getSectionId());
        resp.put("sectionLabel", p.getSectionLabel());
        resp.put("groupName", p.getGroupName());
        resp.put("title", p.getTitle());
        resp.put("difficulty", p.getDifficulty());
        resp.put("description", p.getDescription());
        resp.put("schemaSql", p.getSchemaSql());
        resp.put("schemaDisplay", p.getSchemaDisplay());
        resp.put("starterSql", p.getStarterSql());
        resp.put("savedSql", savedSqlMap.get(p.getId()));
        resp.put("hints", p.getHints());
        resp.put("editorial", p.getEditorial());
        resp.put("referenceSql", p.getReferenceSql());
        resp.put("companyTags", p.getCompanyTags());
        resp.put("topicTags", p.getTopicTags());
        resp.put("allowDml", p.isAllowDml());
        resp.put("solved", solvedIds.contains(p.getId()));
        resp.put("totalTestCases", p.getTestCases().size());
        resp.put("sampleInputTables", sampleInputTables);
        resp.put("visibleTestCases", visibleTestCases);
        sendJson(exchange, 200, resp);
    }

    private void handleExecute(HttpExchange exchange, String problemId, boolean isSubmit) throws Exception {
        SqlProblem problem = contentLoader.getProblemById(problemId);
        if (problem == null) {
            sendError(exchange, 404, "Problem not found: " + problemId);
            return;
        }

        JsonObject body = gson.fromJson(readRequestBody(exchange), JsonObject.class);
        String userSql = (body != null && body.has("sql") && !body.get("sql").isJsonNull())
                ? body.get("sql").getAsString() : "";
        String contestId = (body != null && body.has("contestId") && !body.get("contestId").isJsonNull())
                ? body.get("contestId").getAsString() : null;

        // Execute user SQL in isolated PostgreSQL sandbox
        ExecutionResult result = sandboxService.evaluate(problem, userSql, isSubmit);

        if (isSubmit) {
            boolean accepted = "ACCEPTED".equals(result.getVerdict());

            Submission sub = new Submission();
            sub.setProblemId(problem.getId());
            sub.setProblemTitle(problem.getTitle());
            sub.setChapterId(problem.getChapterId());
            sub.setContestId(contestId);
            sub.setSubmittedSql(userSql);
            sub.setVerdict(result.getVerdict());
            sub.setPassedTests(result.getPassedTests());
            sub.setTotalTests(result.getTotalTests());
            sub.setExecutionMs(result.getTotalExecutionMs());
            sub.setErrorMessage(result.getErrorMessage());

            long subId = submissionDao.saveSubmission(sub);
            result.setSubmissionId(subId);

            // Persist problem solved status ONLY when verdict == ACCEPTED
            boolean newlySolved = progressDao.recordProblemAttempt(
                    problem.getId(), problem.getChapterId(), userSql, accepted);
            result.setNewlySolved(newlySolved);

            // If submitted inside a Contest, refresh contest solved count in PostgreSQL
            if (contestId != null && !contestId.isBlank()) {
                Contest contest = contentLoader.getContestById(contestId);
                if (contest != null) {
                    Set<String> solved = progressDao.getSolvedProblemIds();
                    int cSolved = 0;
                    for (String pid : contest.getProblemIds()) {
                        if (solved.contains(pid)) cSolved++;
                    }
                    progressDao.updateContestSolvedCount(contestId, cSolved);
                }
            }
        }

        sendJson(exchange, 200, result);
    }
}
