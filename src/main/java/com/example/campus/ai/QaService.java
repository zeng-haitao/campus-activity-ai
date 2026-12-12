package com.example.campus.ai;

import org.springframework.stereotype.Service;

/**
 * 校园活动策划问答服务，对应个人软件的活动策划问答用户故事。
 */
@Service
public class QaService {

    private static final String SYSTEM_PROMPT =
            "你是校园活动策划助手，面向学生干部回答活动策划相关问题。"
            + "若用户问题缺少必要信息，请明确指出需要补充哪些内容；"
            + "若问题与校园活动策划无关，请明确说明你无法处理该类问题。";

    private final LlmClient llmClient;

    public QaService(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    public String ask(String question) {
        return llmClient.chat(SYSTEM_PROMPT, question);
    }
}
