package com.example.campus.rag;

import com.example.campus.ai.LlmClient;
import com.example.campus.ai.prompt.PromptTemplates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * RAG 编排服务：检索→上下文组织→模型调用→带出处回答。
 */
@Service
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    private static final int TOP_K = 3;

    private final TfidfRetriever retriever;

    private final LlmClient llmClient;

    public RagService(TfidfRetriever retriever, LlmClient llmClient) {
        this.retriever = retriever;
        this.llmClient = llmClient;
    }

    public RagAnswer answer(String question) {
        List<ScoredChunk> results = retriever.search(question, TOP_K);
        if (results.isEmpty()) {
            log.warn("检索无相关片段 question={}", question);
            return RagAnswer.insufficient();
        }

        StringBuilder userPrompt = new StringBuilder("参考资料：\n");
        for (int i = 0; i < results.size(); i++) {
            KnowledgeChunk chunk = results.get(i).getChunk();
            userPrompt.append("[").append(i + 1).append("] 来源：")
                    .append(chunk.getSource())
                    .append("（").append(chunk.getSection()).append("）\n")
                    .append(chunk.getContent()).append("\n");
        }
        userPrompt.append("\n用户问题：").append(question);

        String answer = llmClient.chat(PromptTemplates.SYSTEM_RAG, userPrompt.toString());
        log.info("RAG 回答生成完成 来源数={} 答案长度={}", results.size(), answer.length());
        return RagAnswer.of(answer, results);
    }
}
