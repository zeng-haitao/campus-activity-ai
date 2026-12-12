package com.example.campus.dto;

/**
 * 方案分节响应。
 */
public class SectionResponse {

    private String sectionType;

    private String content;

    public SectionResponse() {
    }

    public SectionResponse(String sectionType, String content) {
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
