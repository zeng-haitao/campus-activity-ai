package com.example.campus;

import com.example.campus.rag.ScoredChunk;
import com.example.campus.rag.TfidfRetriever;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TF-IDF 检索测试：Top-k 排序、评分与无结果处理。
 */
@SpringBootTest
class RagRetrieverTest {

    @Autowired
    private TfidfRetriever retriever;

    @Test
    void shouldReturnTopKOrderedByScore() {
        List<ScoredChunk> results = retriever.search("社团活动审批需要提前几天", 3);
        assertTrue(results.size() >= 1, "应至少检索到一个片段");
        for (ScoredChunk scored : results) {
            System.out.println("片段=" + scored.getChunk().getChunkId()
                    + " 评分=" + scored.getScore());
        }
        for (int i = 1; i < results.size(); i++) {
            assertTrue(results.get(i - 1).getScore() >= results.get(i).getScore(),
                    "结果应按评分降序排列");
        }
    }

    @Test
    void irrelevantQueryShouldReturnEmpty() {
        List<ScoredChunk> results = retriever.search("量子力学薛定谔方程推导", 3);
        System.out.println("无关查询返回片段数=" + results.size());
        assertTrue(results.isEmpty(), "无关问题应返回空结果以触发资料不足提示");
    }
}
