package com.queryforge.web;

import com.queryforge.dao.ProgressRepository;
import com.queryforge.model.Contest;
import com.queryforge.model.ContestAttempt;
import com.queryforge.model.SqlProblem;
import com.queryforge.service.ContentLoaderService;
import com.sun.net.httpserver.HttpExchange;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles Timed SQL Contests endpoints:
 * - GET  /api/contests
 * - GET  /api/contests/{contestId}
 * - POST /api/contests/{contestId}/start
 * - POST /api/contests/{contestId}/finish
 */
public class ContestApiHandler extends BaseHttpHandler {
    private final ContentLoaderService contentLoader;
    private final ProgressRepository progressDao;

    public ContestApiHandler(ContentLoaderService contentLoader, ProgressRepository progressDao) {
        this.contentLoader = contentLoader;
        this.progressDao = progressDao;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String[] parts = pathParts(exchange);

        // GET /api/contests
        if ("GET".equalsIgnoreCase(method) && parts.length == 2 && "contests".equals(parts[1])) {
            Set<String> solved = progressDao.getSolvedProblemIds();
            Map<String, ContestAttempt> attempts = progressDao.getAllContestAttempts();
            List<Map<String, Object>> list = new ArrayList<>();

            for (Contest c : contentLoader.getContests()) {
                list.add(buildContestSummary(c, solved, attempts.get(c.getId())));
            }
            sendJson(exchange, 200, list);
            return;
        }

        // GET /api/contests/{contestId}
        if ("GET".equalsIgnoreCase(method) && parts.length == 3 && "contests".equals(parts[1])) {
            Contest contest = contentLoader.getContestById(parts[2]);
            if (contest == null) {
                sendError(exchange, 404, "Contest not found: " + parts[2]);
                return;
            }
            Set<String> solved = progressDao.getSolvedProblemIds();
            ContestAttempt attempt = progressDao.getAllContestAttempts().get(contest.getId());
            sendJson(exchange, 200, buildContestDetail(contest, solved, attempt));
            return;
        }

        // POST /api/contests/{contestId}/start
        if ("POST".equalsIgnoreCase(method) && parts.length == 4
                && "contests".equals(parts[1]) && "start".equals(parts[3])) {
            Contest contest = contentLoader.getContestById(parts[2]);
            if (contest == null) {
                sendError(exchange, 404, "Contest not found: " + parts[2]);
                return;
            }
            ContestAttempt attempt = progressDao.startOrResumeContest(
                    contest.getId(), contest.getDurationMinutes(), contest.getProblemIds().size());
            Set<String> solved = progressDao.getSolvedProblemIds();
            sendJson(exchange, 200, buildContestDetail(contest, solved, attempt));
            return;
        }

        // POST /api/contests/{contestId}/finish
        if ("POST".equalsIgnoreCase(method) && parts.length == 4
                && "contests".equals(parts[1]) && "finish".equals(parts[3])) {
            Contest contest = contentLoader.getContestById(parts[2]);
            if (contest == null) {
                sendError(exchange, 404, "Contest not found: " + parts[2]);
                return;
            }
            Set<String> solved = progressDao.getSolvedProblemIds();
            int solvedCount = countSolvedInContest(contest, solved);
            ContestAttempt attempt = progressDao.finishContest(
                    contest.getId(), solvedCount, contest.getProblemIds().size());
            sendJson(exchange, 200, buildContestDetail(contest, solved, attempt));
            return;
        }

        sendError(exchange, 404, "Contest API route not found");
    }

    private Map<String, Object> buildContestSummary(Contest c, Set<String> solved, ContestAttempt attempt) {
        int solvedCount = countSolvedInContest(c, solved);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("number", c.getNumber());
        m.put("title", c.getTitle());
        m.put("category", c.getCategory());
        m.put("description", c.getDescription());
        m.put("durationMinutes", c.getDurationMinutes());
        m.put("totalProblems", c.getProblemIds().size());
        m.put("solvedCount", solvedCount);
        m.put("targetCompanies", c.getTargetCompanies());
        m.put("status", attempt != null ? attempt.getStatus() : "NOT_STARTED");
        m.put("startedAt", attempt != null ? attempt.getStartedAt() : null);
        m.put("finishedAt", attempt != null ? attempt.getFinishedAt() : null);
        m.put("remainingSeconds", attempt != null ? attempt.getRemainingSeconds() : c.getDurationMinutes() * 60L);
        return m;
    }

    private Map<String, Object> buildContestDetail(Contest c, Set<String> solved, ContestAttempt attempt) {
        Map<String, Object> detail = buildContestSummary(c, solved, attempt);
        List<Map<String, Object>> problems = new ArrayList<>();
        int idx = 1;
        for (String pid : c.getProblemIds()) {
            SqlProblem p = contentLoader.getProblemById(pid);
            if (p == null) continue;
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("number", idx++);
            pm.put("id", p.getId());
            pm.put("chapterId", p.getChapterId());
            pm.put("sectionId", p.getSectionId());
            pm.put("sectionLabel", p.getSectionLabel());
            pm.put("title", p.getTitle());
            pm.put("difficulty", p.getDifficulty());
            pm.put("companyTags", p.getCompanyTags());
            pm.put("topicTags", p.getTopicTags());
            pm.put("solved", solved.contains(p.getId()));
            problems.add(pm);
        }
        detail.put("problems", problems);
        return detail;
    }

    private int countSolvedInContest(Contest c, Set<String> solved) {
        int count = 0;
        for (String pid : c.getProblemIds()) {
            if (solved.contains(pid)) count++;
        }
        return count;
    }
}
