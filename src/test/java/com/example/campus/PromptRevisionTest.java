package com.example.campus;

import com.example.campus.ai.LlmClient;
import com.example.campus.ai.prompt.ContextCleaner;
import com.example.campus.ai.prompt.PromptTemplates;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prompt 版本对比与上下文精简的真实调用测试。
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".*\\S.*")
class PromptRevisionTest {

    @Autowired
    private LlmClient client;

    @Test
    void compareV1AndV2OnSameQuestion() {
        String question = "我想办个活动，帮我出个方案";
        String answerV1 = client.chat(PromptTemplates.SYSTEM_V1, question);
        String answerV2 = client.chat(PromptTemplates.SYSTEM_V2, question);
        System.out.println("V1长度=" + answerV1.length() + " V2长度=" + answerV2.length());
        System.out.println("V2回答=" + answerV2);
        // V2 明确要求信息不足时列出“需要补充”
        assertTrue(answerV2.contains("需要补充"));
    }

    @Test
    void contextShouldRemoveDuplicateAndIrrelevant() {
        String raw = "我们班要办40人主题班会\n我们班要办40人主题班会\n我们班要办40人主题班会\n"
                + "～～～\n预算200元\n预算200元";
        String cleaned = ContextCleaner.trim(raw);
        System.out.println("原始长度=" + raw.length() + " 精简后长度=" + cleaned.length());
        System.out.println("精简内容=" + cleaned);
        assertTrue(cleaned.length() < raw.length());

        String answer = client.chat(PromptTemplates.SYSTEM_V2, cleaned);
        System.out.println("精简后回答长度=" + answer.length());
        assertTrue(answer.length() > 0);
    }
}
