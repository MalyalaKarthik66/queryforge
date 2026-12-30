package com.queryforge.model;

/**
 * Represents a verbatim theory section extracted directly from the user's
 * ChatGPT SQL study response markdown files.
 */
public class TheorySection extends CourseItem {
    private String sectionCode;
    private String markdownContent;
    private boolean read;

    public TheorySection() {
    }

    public TheorySection(String id, String chapterId, String sectionCode, String title,
                         String markdownContent, int orderIndex) {
        super(id, chapterId, title, orderIndex);
        this.sectionCode = sectionCode;
        this.markdownContent = markdownContent;
    }

    @Override
    public String getItemType() {
        return "THEORY";
    }

    public String getSectionCode() {
        return sectionCode;
    }

    public void setSectionCode(String sectionCode) {
        this.sectionCode = sectionCode;
    }

    public String getMarkdownContent() {
        return markdownContent;
    }

    public void setMarkdownContent(String markdownContent) {
        this.markdownContent = markdownContent;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }
}
