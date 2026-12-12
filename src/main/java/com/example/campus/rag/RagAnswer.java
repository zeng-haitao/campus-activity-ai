package com.example.campus.rag;

import java.util.ArrayList;
import java.util.List;

/**
 * RAG 回答结果，含答案与来源信息。
 */
public class RagAnswer {

    private boolean sufficient;

    private String answer;

    private List<SourceInfo> sources = new ArrayList<>();

    public static class SourceInfo {

        private final String chunkId;

        private final String source;

        private final double score;

        public SourceInfo(String chunkId, String source, double score) {
            this.chunkId = chunkId;
            this.source = source;
            this.score = score;
        }

        public String getChunkId() {
            return chunkId;
        }

        public String getSource() {
            return source;
        }

        public double getScore() {
            return score;
        }
    }

    public static RagAnswer insufficient() {
        RagAnswer result = new RagAnswer();
        result.sufficient = false;
        result.answer = "资料不足，无法根据现有资料回答。";
        return result;
    }

    public static RagAnswer of(String answer, List<ScoredChunk> results) {
        RagAnswer result = new RagAnswer();
        result.sufficient = true;
        result.answer = answer;
        for (ScoredChunk scored : results) {
            KnowledgeChunk chunk = scored.getChunk();
            result.sources.add(new SourceInfo(chunk.getChunkId(), chunk.getSource(), scored.getScore()));
        }
        return result;
    }

    public boolean isSufficient() {
        return sufficient;
    }

    public String getAnswer() {
        return answer;
    }

    public List<SourceInfo> getSources() {
        return sources;
    }
}
