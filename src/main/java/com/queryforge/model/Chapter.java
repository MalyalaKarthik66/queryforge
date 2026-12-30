package com.queryforge.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents one of the 7 chapters in QueryForge:
 * Chapters 1-6 correspond to the 6 SQL study responses (verbatim theory + section problems + question bank).
 * Chapter 7 is the Company-Tagged SWE/SDE Placement & OA Question Bank.
 */
public class Chapter {
    private String id;
    private int number;
    private String title;
    private String subtitle;
    private String badge;
    private List<TheorySection> sections = new ArrayList<>();
    private List<SqlProblem> problems = new ArrayList<>();

    public Chapter() {
    }

    public Chapter(String id, int number, String title, String subtitle, String badge) {
        this.id = id;
        this.number = number;
        this.title = title;
        this.subtitle = subtitle;
        this.badge = badge;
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

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public String getBadge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = badge;
    }

    public List<TheorySection> getSections() {
        return sections;
    }

    public void setSections(List<TheorySection> sections) {
        this.sections = sections;
    }

    public List<SqlProblem> getProblems() {
        return problems;
    }

    public void setProblems(List<SqlProblem> problems) {
        this.problems = problems;
    }

    public int getTotalItems() {
        return sections.size() + problems.size();
    }
}
