package com.queryforge.web;

import com.google.gson.JsonObject;
import com.queryforge.dao.ProgressRepository;
import com.queryforge.dao.SubmissionRepository;
import com.queryforge.model.Chapter;
import com.queryforge.model.ContestAttempt;
import com.queryforge.model.TimetableItem;
import com.queryforge.service.ContentLoaderService;
import com.queryforge.service.TimetableService;
import com.sun.net.httpserver.HttpExchange;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles overall course progress summary, 30-day timetable, and global submissions history:
 * - GET  /api/progress/summary
 * - GET  /api/timetable
 * - POST /api/timetable/start-date
 * - GET  /api/submissions
 */
public class ProgressApiHandler extends BaseHttpHandler {
    private final ContentLoaderService contentLoader;
    private final ProgressRepository progressDao;
    private final SubmissionRepository submissionDao;
    private final TimetableService timetableService;

    public ProgressApiHandler(ContentLoaderService contentLoader,
                              ProgressRepository progressDao,
                              SubmissionRepository submissionDao,
                              TimetableService timetableService) {
        this.contentLoader = contentLoader;
        this.progressDao = progressDao;
        this.submissionDao = submissionDao;
        this.timetableService = timetableService;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String[] parts = pathParts(exchange);

        // GET /api/progress/summary
        if ("GET".equalsIgnoreCase(method) && parts.length == 3
                && "progress".equals(parts[1]) && "summary".equals(parts[2])) {
            Set<String> readSections = progressDao.getReadSectionIds();
            Set<String> solvedProblems = progressDao.getSolvedProblemIds();
            Map<String, ContestAttempt> attempts = progressDao.getAllContestAttempts();

            int totalSections = 0;
            int totalProblems = 0;
            for (Chapter ch : contentLoader.getChapters()) {
                totalSections += ch.getSections().size();
                totalProblems += ch.getProblems().size();
            }
            int totalItems = totalSections + totalProblems;
            int completedItems = readSections.size() + solvedProblems.size();

            long completedContests = attempts.values().stream()
                    .filter(a -> "COMPLETED".equals(a.getStatus())).count();

            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("totalItems", totalItems);
            summary.put("completedItems", completedItems);
            summary.put("percent", totalItems == 0 ? 0 : Math.round(100.0 * completedItems / totalItems));
            summary.put("readSections", readSections.size());
            summary.put("totalSections", totalSections);
            summary.put("solvedProblems", solvedProblems.size());
            summary.put("totalProblems", totalProblems);
            summary.put("completedContests", completedContests);
            summary.put("totalContests", contentLoader.getContests().size());
            sendJson(exchange, 200, summary);
            return;
        }

        // GET /api/timetable
        if ("GET".equalsIgnoreCase(method) && parts.length == 2 && "timetable".equals(parts[1])) {
            sendJson(exchange, 200, buildTimetablePayload());
            return;
        }

        // POST /api/timetable/start-date
        if ("POST".equalsIgnoreCase(method) && parts.length == 3
                && "timetable".equals(parts[1]) && "start-date".equals(parts[2])) {
            JsonObject body = gson.fromJson(readRequestBody(exchange), JsonObject.class);
            if (body == null || !body.has("startDate")) {
                throw new IllegalArgumentException("startDate (yyyy-MM-dd) is required.");
            }
            LocalDate parsed = LocalDate.parse(body.get("startDate").getAsString().trim());
            progressDao.saveSetting("timetable_start_date", parsed.toString());
            sendJson(exchange, 200, buildTimetablePayload());
            return;
        }

        // GET /api/submissions
        if ("GET".equalsIgnoreCase(method) && parts.length == 2 && "submissions".equals(parts[1])) {
            sendJson(exchange, 200, submissionDao.getRecentSubmissions(100));
            return;
        }

        sendError(exchange, 404, "Progress API route not found");
    }

    private Map<String, Object> buildTimetablePayload() throws Exception {
        String startStr = progressDao.getSetting("timetable_start_date", LocalDate.now().toString());
        LocalDate startDate;
        try {
            startDate = LocalDate.parse(startStr);
        } catch (Exception e) {
            startDate = LocalDate.now();
        }

        Set<String> readSections = progressDao.getReadSectionIds();
        Set<String> solvedProblems = progressDao.getSolvedProblemIds();
        Map<String, ContestAttempt> attempts = progressDao.getAllContestAttempts();

        List<TimetableItem> items = timetableService.buildTimetable(
                startDate, contentLoader.getChapters(), contentLoader.getContests(),
                readSections, solvedProblems, attempts);

        long completedMilestones = items.stream().filter(TimetableItem::isCompleted).count();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("startDate", startDate.toString());
        payload.put("targetFinishDate", startDate.plusDays(25).toString());
        payload.put("revisionEndDate", startDate.plusDays(29).toString());
        payload.put("completedMilestones", completedMilestones);
        payload.put("totalMilestones", items.size());
        payload.put("items", items);
        return payload;
    }
}
