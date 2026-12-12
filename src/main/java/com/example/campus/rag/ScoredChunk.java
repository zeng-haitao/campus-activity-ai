package com.example.campus.rag;

/**
 * 带相关性评分的检索结果。
 */
public class ScoredChunk {

    private final KnowledgeChunk chunk;

    private final double score;

    public ScoredChunk(KnowledgeChunk chunk, double score) {
        this.chunk = chunk;
        this.score = score;
    }

    public KnowledgeChunk getChunk() {
        return chunk;
    }

    public double getScore() {
        return score;
    }
}
