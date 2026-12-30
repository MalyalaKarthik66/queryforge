package com.queryforge.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a timed SQL Contest (30-40 minutes) containing chapter-aligned
 * and placement/OA problems with topic reference badges.
 */
public class Contest {
    private String id;
    private int number;
    private String title;
    private String category;         // CHAPTER_CONTEST, GRAND_TEST, PLACEMENT_OA
    private String description;
    private int durationMinutes;     // 30 to 40 minutes
    private List<String> problemIds = new ArrayList<>();
    private List<String> targetCompanies = new ArrayList<>();

    public Contest() {
    }

    public Contest(String id, int number, String title, String category, String description,
                   int durationMinutes, List<String> problemIds, List<String> targetCompanies) {
        this.id = id;
        this.number = number;
        this.title = title;
        this.category = category;
        this.description = description;
        this.durationMinutes = durationMinutes;
        this.problemIds = problemIds;
        this.targetCompanies = targetCompanies;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public List<String> getProblemIds() {
        return problemIds;
    }

    public void setProblemIds(List<String> problemIds) {
        this.problemIds = problemIds;
    }

    public List<String> getTargetCompanies() {
        return targetCompanies;
    }

    public void setTargetCompanies(List<String> targetCompanies) {
        this.targetCompanies = targetCompanies;
    }
}
