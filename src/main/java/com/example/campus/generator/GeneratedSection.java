package com.example.campus.generator;

/**
 * 生成方案的单个分节。
 */
public class GeneratedSection {

    private String sectionType;

    private String content;

    public GeneratedSection() {
    }

    public GeneratedSection(String sectionType, String content) {
        this.sectionType = sectionType;
        this.content = content;
    }

    public String getSectionType() {
        return sectionType;
    }

    public void setSectionType(String sectionType) {
        this.sectionType = sectionType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
