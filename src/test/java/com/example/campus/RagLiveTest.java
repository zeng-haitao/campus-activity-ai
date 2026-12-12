package com.example.campus;

import com.example.campus.rag.RagAnswer;
import com.example.campus.rag.RagService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RAG 端到端真实调用测试。
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".*\\S.*")
class RagLiveTest {

    @Autowired
    private RagService ragService;

    @Test
    void endToEndShouldAnswerWithSources() {
        RagAnswer result = ragService.answer("社团活动审批需要提前几天？");
        assertTrue(result.isSufficient());
        System.out.println("RAG回答=" + result.getAnswer());
        System.out.println("来源数=" + result.getSources().size());
        for (RagAnswer.SourceInfo source : result.getSources()) {
            System.out.println("来源=" + source.getSource() + " 评分=" + source.getScore());
        }
        assertTrue(result.getSources().size() >= 1);
    }

    @Test
    void irrelevantQuestionShouldReturnInsufficient() {
        RagAnswer result = ragService.answer("量子力学薛定谔方程推导");
        assertFalse(result.isSufficient());
        System.out.println("资料不足提示=" + result.getAnswer());
    }
}
