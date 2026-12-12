package com.example.campus.rag;

/**
 * 知识库片段，含内容与来源元数据。
 */
public class KnowledgeChunk {

    private final String chunkId;

    private final String source;

    private final String section;

    private final String content;

    public KnowledgeChunk(String chunkId, String source, String section, String content) {
        this.chunkId = chunkId;
        this.source = source;
        this.section = section;
        this.content = content;
    }

    public String getChunkId() {
        return chunkId;
    }

    public String getSource() {
        return source;
    }

    public String getSection() {
        return section;
    }

    public String getContent() {
        return content;
    }
}
