package com.queryforge.model;

/**
 * Abstract base class representing any learning item inside a Chapter
 * (either a TheorySection or a SqlProblem).
 *
 * Demonstrates Inheritance and Polymorphism in Core Java:
 * both TheorySection and SqlProblem share id, chapterId, title, and display order,
 * while overriding getItemType() to identify their concrete role.
 */
public abstract class CourseItem {
    private String id;
    private String chapterId;
    private String title;
    private int orderIndex;

    protected CourseItem() {
    }

    protected CourseItem(String id, String chapterId, String title, int orderIndex) {
        this.id = id;
        this.chapterId = chapterId;
        this.title = title;
        this.orderIndex = orderIndex;
    }

    public abstract String getItemType();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }
}
