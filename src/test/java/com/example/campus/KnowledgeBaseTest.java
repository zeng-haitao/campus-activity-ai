package com.example.campus;

import com.example.campus.rag.KnowledgeChunk;
import com.example.campus.rag.KnowledgeBaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 知识库加载与切分测试，含片段抽查。
 */
@SpringBootTest
class KnowledgeBaseTest {

    @Autowired
    private KnowledgeBaseService knowledgeBase;

    @Test
    void shouldLoadDocumentsAndSplitIntoChunks() {
        List<KnowledgeChunk> chunks = knowledgeBase.getChunks();
        assertTrue(chunks.size() >= 8, "片段数应不少于8");

        // 抽查前 3 个片段，验证内容与元数据
        for (int i = 0; i < 3; i++) {
            KnowledgeChunk chunk = chunks.get(i);
            System.out.println("片段编号=" + chunk.getChunkId()
                    + " 来源=" + chunk.getSource() + " 小节=" + chunk.getSection());
            System.out.println("片段内容=" + chunk.getContent());
            assertNotNull(chunk.getContent());
            assertTrue(chunk.getContent().length() <= 200);
        }
    }
}
