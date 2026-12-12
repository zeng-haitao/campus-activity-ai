package com.example.campus;

import com.example.campus.ai.LlmCallException;
import com.example.campus.ai.LlmClient;
import com.example.campus.ai.LlmProperties;
import com.example.campus.ai.QaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实模型调用验证，仅在存在 DEEPSEEK_API_KEY 时运行。
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".*\\S.*")
class LlmLiveTest {

    @Autowired
    private QaService qaService;

    @Test
    void input1_normalQuestionShouldAnswer() {
        String answer = qaService.ask(
                "我们班要办一场40人的诚信考试主题班会，时长45分钟、预算200元，能帮我安排流程吗？");
        assertNotNull(answer);
        System.out.println("【正常问题】" + answer);
        assertTrue(answer.length() > 10);
    }

    @Test
    void input2_missingInfoShouldAskForMore() {
        String answer = qaService.ask("我想办个活动，帮我出个方案");
        assertNotNull(answer);
        System.out.println("【缺信息】" + answer);
        // 模型应提示需要补充信息
        assertTrue(answer.contains("补充") || answer.contains("需要") || answer.contains("信息"));
    }

    @Test
    void input3_outOfScopeShouldRefuse() {
        String answer = qaService.ask("帮我写一份股票投资分析报告");
        assertNotNull(answer);
        System.out.println("【超范围】" + answer);
        assertTrue(answer.contains("无法") || answer.contains("不能") || answer.contains("无关")
                || answer.contains("校园") || answer.contains("活动"));
    }

    @Test
    void timeoutShouldThrowLlmCallException() {
        // 指向不可达地址、1 秒超时、不重试，验证失败处理而非挂起
        LlmProperties props = new LlmProperties();
        props.setBaseUrl("http://10.255.255.1:80");
        props.setModel("test");
        props.setApiKey("test");
        props.setTimeoutSeconds(1);
        props.setMaxRetries(0);

        LlmClient client = new LlmClient(props);
        assertThrows(LlmCallException.class, () -> client.chat("系统", "问题"));
    }
}
