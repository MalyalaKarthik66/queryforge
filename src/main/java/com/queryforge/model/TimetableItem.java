package com.queryforge.model;

/**
 * Represents one milestone in the 30-day SQL preparation timetable.
 * Chapters and contests complete by Day 26, leaving Days 27-30 for final revision.
 */
public class TimetableItem {
    private String id;
    private String dayRange;      // e.g., "Day 1 - Day 3"
    private String targetDate;    // ISO yyyy-MM-dd deadline
    private String title;
    private String subtitle;
    private String linkedChapterId;
    private String linkedContestId;
    private int completedCount;
    private int totalCount;
    private boolean completed;
    private boolean overdue;

    public TimetableItem() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDayRange() {
        return dayRange;
    }

    public void setDayRange(String dayRange) {
        this.dayRange = dayRange;
    }

    public String getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(String targetDate) {
        this.targetDate = targetDate;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public String getLinkedChapterId() {
        return linkedChapterId;
    }

    public void setLinkedChapterId(String linkedChapterId) {
        this.linkedChapterId = linkedChapterId;
    }

    public String getLinkedContestId() {
        return linkedContestId;
    }

    public void setLinkedContestId(String linkedContestId) {
        this.linkedContestId = linkedContestId;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public void setCompletedCount(int completedCount) {
        this.completedCount = completedCount;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public boolean isOverdue() {
        return overdue;
    }

    public void setOverdue(boolean overdue) {
        this.overdue = overdue;
    }
}
