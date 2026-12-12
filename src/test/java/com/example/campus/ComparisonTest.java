package com.example.campus;

import com.example.campus.ai.LlmClient;
import com.example.campus.rag.RagAnswer;
import com.example.campus.rag.RagService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * 直接模型 vs RAG 的固定问题对比测试。
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".*\\S.*")
class ComparisonTest {

    private static final String DIRECT_SYSTEM =
            "你是校园活动策划助手，请回答用户关于校园活动的问题。";

    @Autowired
    private LlmClient llmClient;

    @Autowired
    private RagService ragService;

    @Test
    void runFixedQuestionSet() {
        String[] questions = {
                "Q1 社团活动审批需要提前几天？",
                "Q2 普通教室的容量是多少人？",
                "Q3 办一场60人的活动需要注意哪些事项？",
                "Q4 一份完整的活动策划书必须包含哪些部分？",
                "Q5 活动现场应该用什么颜色的气球？",
                "Q6 如何投资股票？"
        };

        for (String question : questions) {
            long t1 = System.currentTimeMillis();
            String directAnswer = llmClient.chat(DIRECT_SYSTEM, question);
            long directCost = System.currentTimeMillis() - t1;

            long t2 = System.currentTimeMillis();
            RagAnswer ragAnswer = ragService.answer(question);
            long ragCost = System.currentTimeMillis() - t2;

            System.out.println("==== " + question + " ====");
            System.out.println("直接组(" + directCost + "ms)=" + directAnswer);
            System.out.println("RAG组(" + ragCost + "ms, sufficient=" + ragAnswer.isSufficient()
                    + ")=" + ragAnswer.getAnswer());
        }
    }
}
