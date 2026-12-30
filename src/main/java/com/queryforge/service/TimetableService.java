package com.queryforge.service;

import com.queryforge.model.Chapter;
import com.queryforge.model.Contest;
import com.queryforge.model.ContestAttempt;
import com.queryforge.model.SqlProblem;
import com.queryforge.model.TheorySection;
import com.queryforge.model.TimetableItem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generates the 30-day SQL Master Preparation Timetable.
 *
 * Schedule math (per user requirement):
 * - Total plan window: 30 days (under 1 month)
 * - All 7 chapters and 14 contests finish by Day 26
 * - Days 27 to 30 (4 days) are dedicated exclusively to final revision and mock review
 * - Automatically ticks milestones as completed when their chapter/contest reaches 100%!
 */
public class TimetableService {

    public List<TimetableItem> buildTimetable(LocalDate startDate,
                                              List<Chapter> chapters,
                                              List<Contest> contests,
                                              Set<String> readSectionIds,
                                              Set<String> solvedProblemIds,
                                              Map<String, ContestAttempt> contestAttempts) {
        List<TimetableItem> items = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // Day 1-2: Chapter 1 + Contest 1
        items.add(chapterMilestone("tt-ch1", "Day 1 – Day 2", startDate.plusDays(1), today,
                "Chapter 1: SQL Foundations, Filtering & NULL Logic",
                "Read sections 1.0–1.4, solve section problems, Question Bank & Contest 1",
                findChapter(chapters, "ch1"), "contest-1", readSectionIds, solvedProblemIds));

        // Day 3-5: Chapter 2 + Contest 2
        items.add(chapterMilestone("tt-ch2", "Day 3 – Day 5", startDate.plusDays(4), today,
                "Chapter 2: Joins, Aggregation, Subqueries & CTEs",
                "Master multi-table joins, GROUP BY, set operations, CTEs & Contest 2",
                findChapter(chapters, "ch2"), "contest-2", readSectionIds, solvedProblemIds));

        // Day 6-9: Chapter 3 + Contest 3 + Grand Test I (Ch 1-3)
        items.add(chapterMilestone("tt-ch3", "Day 6 – Day 9", startDate.plusDays(8), today,
                "Chapter 3: Window Functions & Analytical SQL",
                "Ranking, Top-N, LAG/LEAD, Gaps & Islands, Contest 3 + Grand Test I",
                findChapter(chapters, "ch3"), "contest-4", readSectionIds, solvedProblemIds));

        // Day 10-12: Chapter 4 + Contest 5
        items.add(chapterMilestone("tt-ch4", "Day 10 – Day 12", startDate.plusDays(11), today,
                "Chapter 4: Transactions, Concurrency & Schema Design",
                "Upserts (ON CONFLICT), DML RETURNING, Row Locking & Contest 5",
                findChapter(chapters, "ch4"), "contest-5", readSectionIds, solvedProblemIds));

        // Day 13-16: Chapter 5 + Contest 6
        items.add(chapterMilestone("tt-ch5", "Day 13 – Day 16", startDate.plusDays(15), today,
                "Chapter 5: Performance, Indexing & Query Optimization",
                "SARGability, Composite/Covering Indexes, EXPLAIN, Keyset Pagination & Contest 6",
                findChapter(chapters, "ch5"), "contest-6", readSectionIds, solvedProblemIds));

        // Day 17-19: Chapter 6 + Contest 7 + Grand Test II (Ch 4-6)
        items.add(chapterMilestone("tt-ch6", "Day 17 – Day 19", startDate.plusDays(18), today,
                "Chapter 6: SQL in Java, JDBC, JPA & Hibernate",
                "ORM SQL, N+1 fixes, DTO projections, Transactions, Contest 7 + Grand Test II",
                findChapter(chapters, "ch6"), "contest-8", readSectionIds, solvedProblemIds));

        // Day 20-23: Chapter 7 Company-Tagged SWE Question Bank
        items.add(chapterMilestone("tt-ch7", "Day 20 – Day 23", startDate.plusDays(22), today,
                "Chapter 7: Company-Tagged SWE Placement Question Bank",
                "Solve 35 real FAANG, FinTech & India High-Tech SWE interview SQL problems",
                findChapter(chapters, "ch7"), null, readSectionIds, solvedProblemIds));

        // Day 24-26: Placement & OA Timed Contests (Contests 9-14)
        TimetableItem oaBlock = new TimetableItem();
        oaBlock.setId("tt-oa-contests");
        oaBlock.setDayRange("Day 24 – Day 26");
        LocalDate oaTarget = startDate.plusDays(25);
        oaBlock.setTargetDate(oaTarget.toString());
        oaBlock.setTitle("FAANG, FinTech & India High-Tech OA Contests (9–14)");
        oaBlock.setSubtitle("Complete 6 timed 40-min placement OA mocks (Amazon, Google, JPMorgan, Juspay, Flipkart)");
        oaBlock.setLinkedContestId("contest-9");
        int oaDone = 0;
        int oaTotal = 0;
        for (Contest c : contests) {
            if ("PLACEMENT_OA".equals(c.getCategory())) {
                oaTotal++;
                ContestAttempt att = contestAttempts.get(c.getId());
                if (att != null && "COMPLETED".equals(att.getStatus())) {
                    oaDone++;
                }
            }
        }
        oaBlock.setCompletedCount(oaDone);
        oaBlock.setTotalCount(oaTotal);
        oaBlock.setCompleted(oaTotal > 0 && oaDone >= oaTotal);
        oaBlock.setOverdue(!oaBlock.isCompleted() && today.isAfter(oaTarget));
        items.add(oaBlock);

        // Day 27-30: 4-Day Final Revision Buffer
        TimetableItem revision = new TimetableItem();
        revision.setId("tt-revision");
        revision.setDayRange("Day 27 – Day 30");
        LocalDate revTarget = startDate.plusDays(29);
        revision.setTargetDate(revTarget.toString());
        revision.setTitle("4-Day Final Revision & Weak-Spot Review");
        revision.setSubtitle("Review chapter revision sheets, re-solve tricky Window/NULL/Join traps & contest misses");
        int totalCourseItems = 0;
        int totalCourseDone = 0;
        for (Chapter ch : chapters) {
            totalCourseItems += ch.getTotalItems();
            totalCourseDone += countChapterDone(ch, readSectionIds, solvedProblemIds);
        }
        revision.setCompletedCount(totalCourseDone);
        revision.setTotalCount(totalCourseItems);
        revision.setCompleted(totalCourseItems > 0 && totalCourseDone >= totalCourseItems);
        revision.setOverdue(!revision.isCompleted() && today.isAfter(revTarget));
        items.add(revision);

        return items;
    }

    private TimetableItem chapterMilestone(String id, String dayRange, LocalDate targetDate, LocalDate today,
                                           String title, String subtitle, Chapter chapter, String linkedContestId,
                                           Set<String> readSectionIds, Set<String> solvedProblemIds) {
        TimetableItem item = new TimetableItem();
        item.setId(id);
        item.setDayRange(dayRange);
        item.setTargetDate(targetDate.toString());
        item.setTitle(title);
        item.setSubtitle(subtitle);
        item.setLinkedChapterId(chapter != null ? chapter.getId() : null);
        item.setLinkedContestId(linkedContestId);

        int total = (chapter != null) ? chapter.getTotalItems() : 0;
        int done = (chapter != null) ? countChapterDone(chapter, readSectionIds, solvedProblemIds) : 0;
        item.setCompletedCount(done);
        item.setTotalCount(total);
        item.setCompleted(total > 0 && done >= total);
        item.setOverdue(!item.isCompleted() && today.isAfter(targetDate));
        return item;
    }

    private int countChapterDone(Chapter ch, Set<String> readSectionIds, Set<String> solvedProblemIds) {
        int done = 0;
        for (TheorySection sec : ch.getSections()) {
            if (readSectionIds.contains(sec.getId())) {
                done++;
            }
        }
        for (SqlProblem p : ch.getProblems()) {
            if (solvedProblemIds.contains(p.getId())) {
                done++;
            }
        }
        return done;
    }

    private Chapter findChapter(List<Chapter> chapters, String chapterId) {
        for (Chapter ch : chapters) {
            if (ch.getId().equals(chapterId)) {
                return ch;
            }
        }
        return null;
    }
}
