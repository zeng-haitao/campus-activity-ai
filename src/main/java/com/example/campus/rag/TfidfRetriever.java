package com.example.campus.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 基于 TF-IDF 的关键词检索器，中文按字符 unigram 与 bigram 匹配。
 */
@Service
public class TfidfRetriever {

    private static final Logger log = LoggerFactory.getLogger(TfidfRetriever.class);

    private static final double SCORE_THRESHOLD = 0.15;

    private final KnowledgeBaseService knowledgeBaseService;

    private List<Map<String, Double>> docVectors = new ArrayList<>();

    private Map<String, Double> idf = new HashMap<>();

    public TfidfRetriever(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @PostConstruct
    public void build() {
        List<KnowledgeChunk> chunks = knowledgeBaseService.getChunks();
        int n = chunks.size();

        Map<String, Integer> documentFrequency = new HashMap<>();
        List<List<String>> docTokens = new ArrayList<>();
        for (KnowledgeChunk chunk : chunks) {
            List<String> tokens = tokenize(chunk.getContent());
            docTokens.add(tokens);
            for (String term : tokens.stream().distinct().collect(Collectors.toList())) {
                documentFrequency.merge(term, 1, Integer::sum);
            }
        }

        for (Map.Entry<String, Integer> entry : documentFrequency.entrySet()) {
            idf.put(entry.getKey(), Math.log((double) n / entry.getValue()) + 1.0);
        }

        for (List<String> tokens : docTokens) {
            Map<String, Long> counts = tokens.stream()
                    .collect(Collectors.groupingBy(t -> t, LinkedHashMap::new, Collectors.counting()));
            Map<String, Double> vector = new HashMap<>();
            for (Map.Entry<String, Long> entry : counts.entrySet()) {
                double tf = (double) entry.getValue() / tokens.size();
                vector.put(entry.getKey(), tf * idf.get(entry.getKey()));
            }
            docVectors.add(vector);
        }
        log.info("TF-IDF 索引构建完成 片段数={}", n);
    }

    public List<ScoredChunk> search(String query, int topK) {
        List<KnowledgeChunk> chunks = knowledgeBaseService.getChunks();
        Map<String, Double> queryVector = buildQueryVector(query);

        List<ScoredChunk> scored = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            double similarity = cosine(queryVector, docVectors.get(i));
            if (similarity >= SCORE_THRESHOLD) {
                scored.add(new ScoredChunk(chunks.get(i), similarity));
            }
        }
        scored.sort(Comparator.comparingDouble(ScoredChunk::getScore).reversed());
        return scored.stream().limit(topK).collect(Collectors.toList());
    }

    private Map<String, Double> buildQueryVector(String query) {
        List<String> tokens = tokenize(query);
        Map<String, Long> counts = tokens.stream()
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));
        Map<String, Double> vector = new HashMap<>();
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            double tf = (double) entry.getValue() / tokens.size();
            double termIdf = idf.getOrDefault(entry.getKey(), 1.0);
            vector.put(entry.getKey(), tf * termIdf);
        }
        return vector;
    }

    private double cosine(Map<String, Double> a, Map<String, Double> b) {
        double dot = 0.0;
        for (Map.Entry<String, Double> entry : a.entrySet()) {
            Double other = b.get(entry.getKey());
            if (other != null) {
                dot += entry.getValue() * other;
            }
        }
        double normA = norm(a);
        double normB = norm(b);
        if (normA == 0 || normB == 0) {
            return 0.0;
        }
        return dot / (normA * normB);
    }

    private double norm(Map<String, Double> vector) {
        double sum = 0.0;
        for (double value : vector.values()) {
            sum += value * value;
        }
        return Math.sqrt(sum);
    }

    private List<String> tokenize(String text) {
        List<Character> chars = new ArrayList<>();
        for (char c : text.toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                chars.add(c);
            }
        }
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < chars.size(); i++) {
            tokens.add(String.valueOf(chars.get(i)));
            if (i + 1 < chars.size()) {
                tokens.add("" + chars.get(i) + chars.get(i + 1));
            }
        }
        return tokens;
    }
}
