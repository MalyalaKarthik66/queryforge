package com.queryforge.web;

import com.google.gson.JsonObject;
import com.queryforge.dao.ProgressRepository;
import com.queryforge.model.Chapter;
import com.queryforge.model.SqlProblem;
import com.queryforge.model.TheorySection;
import com.queryforge.service.ContentLoaderService;
import com.sun.net.httpserver.HttpExchange;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles course, chapter, syllabus, and theory section read-status endpoints:
 * - GET  /api/syllabus
 * - GET  /api/chapters
 * - GET  /api/chapters/{chapterId}
 * - POST /api/sections/{sectionId}/read
 */
public class CourseApiHandler extends BaseHttpHandler {
    private final ContentLoaderService contentLoader;
    private final ProgressRepository progressDao;

    public CourseApiHandler(ContentLoaderService contentLoader, ProgressRepository progressDao) {
        this.contentLoader = contentLoader;
        this.progressDao = progressDao;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String[] parts = pathParts(exchange);

        // GET /api/syllabus
        if ("GET".equalsIgnoreCase(method) && parts.length == 2 && "syllabus".equals(parts[1])) {
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("markdown", contentLoader.getSyllabusMarkdown());
            resp.put("chapters", buildChapterSummaries());
            sendJson(exchange, 200, resp);
            return;
        }

        // GET /api/chapters
        if ("GET".equalsIgnoreCase(method) && parts.length == 2 && "chapters".equals(parts[1])) {
            sendJson(exchange, 200, buildChapterSummaries());
            return;
        }

        // GET /api/chapters/{chapterId}
        if ("GET".equalsIgnoreCase(method) && parts.length == 3 && "chapters".equals(parts[1])) {
            String chapterId = parts[2];
            Chapter chapter = contentLoader.getChapterById(chapterId);
            if (chapter == null) {
                sendError(exchange, 404, "Chapter not found: " + chapterId);
                return;
            }
            sendJson(exchange, 200, buildChapterDetail(chapter));
            return;
        }

        // POST /api/sections/{sectionId}/read
        if ("POST".equalsIgnoreCase(method) && parts.length == 4
                && "sections".equals(parts[1]) && "read".equals(parts[3])) {
            String sectionId = parts[2];
            TheorySection section = contentLoader.getSectionById(sectionId);
            if (section == null) {
                sendError(exchange, 404, "Theory section not found: " + sectionId);
                return;
            }
            JsonObject body = gson.fromJson(readRequestBody(exchange), JsonObject.class);
            boolean read = body == null || !body.has("read") || body.get("read").getAsBoolean();

            progressDao.setSectionRead(section.getId(), section.getChapterId(), read);

            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("sectionId", section.getId());
            resp.put("chapterId", section.getChapterId());
            resp.put("read", read);
            sendJson(exchange, 200, resp);
            return;
        }

        sendError(exchange, 404, "Course API route not found");
    }

    private List<Map<String, Object>> buildChapterSummaries() throws Exception {
        Set<String> readSections = progressDao.getReadSectionIds();
        Set<String> solvedProblems = progressDao.getSolvedProblemIds();

        List<Map<String, Object>> list = new ArrayList<>();
        for (Chapter ch : contentLoader.getChapters()) {
            int readCount = 0;
            for (TheorySection sec : ch.getSections()) {
                if (readSections.contains(sec.getId())) readCount++;
            }
            int solvedCount = 0;
            for (SqlProblem p : ch.getProblems()) {
                if (solvedProblems.contains(p.getId())) solvedCount++;
            }
            int total = ch.getTotalItems();
            int completed = readCount + solvedCount;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ch.getId());
            m.put("number", ch.getNumber());
            m.put("title", ch.getTitle());
            m.put("subtitle", ch.getSubtitle());
            m.put("badge", ch.getBadge());
            m.put("sectionCount", ch.getSections().size());
            m.put("problemCount", ch.getProblems().size());
            m.put("readSections", readCount);
            m.put("solvedProblems", solvedCount);
            m.put("completedItems", completed);
            m.put("totalItems", total);
            m.put("percent", total == 0 ? 0 : Math.round(100.0 * completed / total));
            list.add(m);
        }
        return list;
    }

    private Map<String, Object> buildChapterDetail(Chapter ch) throws Exception {
        Set<String> readSections = progressDao.getReadSectionIds();
        Set<String> solvedProblems = progressDao.getSolvedProblemIds();

        List<Map<String, Object>> sections = new ArrayList<>();
        int readCount = 0;
        for (TheorySection sec : ch.getSections()) {
            boolean isRead = readSections.contains(sec.getId());
            if (isRead) readCount++;
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", sec.getId());
            sm.put("chapterId", sec.getChapterId());
            sm.put("sectionCode", sec.getSectionCode());
            sm.put("title", sec.getTitle());
            sm.put("markdownContent", sec.getMarkdownContent());
            sm.put("read", isRead);
            sections.add(sm);
        }

        List<Map<String, Object>> problems = new ArrayList<>();
        int solvedCount = 0;
        for (SqlProblem p : ch.getProblems()) {
            boolean isSolved = solvedProblems.contains(p.getId());
            if (isSolved) solvedCount++;
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("id", p.getId());
            pm.put("chapterId", p.getChapterId());
            pm.put("sectionId", p.getSectionId());
            pm.put("sectionLabel", p.getSectionLabel());
            pm.put("groupName", p.getGroupName());
            pm.put("title", p.getTitle());
            pm.put("difficulty", p.getDifficulty());
            pm.put("companyTags", p.getCompanyTags());
            pm.put("topicTags", p.getTopicTags());
            pm.put("solved", isSolved);
            problems.add(pm);
        }

        // Previous / Next chapter navigation links (just like MentorPick!)
        List<Chapter> all = contentLoader.getChapters();
        int idx = all.indexOf(ch);
        Map<String, Object> prevCh = null;
        Map<String, Object> nextCh = null;
        if (idx > 0) {
            Chapter prev = all.get(idx - 1);
            prevCh = Map.of("id", prev.getId(), "title", prev.getTitle());
        }
        if (idx >= 0 && idx + 1 < all.size()) {
            Chapter next = all.get(idx + 1);
            nextCh = Map.of("id", next.getId(), "title", next.getTitle());
        }

        int total = ch.getTotalItems();
        int completed = readCount + solvedCount;

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", ch.getId());
        resp.put("number", ch.getNumber());
        resp.put("title", ch.getTitle());
        resp.put("subtitle", ch.getSubtitle());
        resp.put("badge", ch.getBadge());
        resp.put("completedItems", completed);
        resp.put("totalItems", total);
        resp.put("percent", total == 0 ? 0 : Math.round(100.0 * completed / total));
        resp.put("prevChapter", prevCh);
        resp.put("nextChapter", nextCh);
        resp.put("sections", sections);
        resp.put("problems", problems);
        return resp;
    }
}
