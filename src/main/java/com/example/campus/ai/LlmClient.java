package com.example.campus.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * 大模型客户端：封装 OpenAI 兼容调用，含超时、重试与失败处理。
 */
@Component
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final LlmProperties properties;

    private final RestTemplate restTemplate;

    public LlmClient(LlmProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getTimeoutSeconds() * 1000);
        factory.setReadTimeout(properties.getTimeoutSeconds() * 1000);
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * 单轮对话，返回模型文本内容。
     */
    public String chat(String systemPrompt, String userMessage) {
        List<ChatRequest.Message> messages = new ArrayList<>();
        messages.add(new ChatRequest.Message("system", systemPrompt));
        messages.add(new ChatRequest.Message("user", userMessage));
        ChatRequest request = new ChatRequest(properties.getModel(), messages, 0.3);

        ChatResponse body = doPost(request);
        String content = body.getChoices().get(0).getMessage().getContent();
        log.info("模型调用成功 length={}", content.length());
        return content;
    }

    /**
     * 单轮对话，返回完整响应（含内容与 Token 用量），便于上层记录用量。
     */
    public ChatResponse chatResponse(String systemPrompt, String userMessage, double temperature) {
        List<ChatRequest.Message> messages = new ArrayList<>();
        messages.add(new ChatRequest.Message("system", systemPrompt));
        messages.add(new ChatRequest.Message("user", userMessage));
        ChatRequest request = new ChatRequest(properties.getModel(), messages, temperature);
        return doPost(request);
    }

    /**
     * 带工具定义的多轮调用，返回完整响应（可能含工具调用请求）。
     */
    public ChatResponse complete(List<ChatRequest.Message> messages, List<ToolDefinition> tools) {
        ChatRequest request = new ChatRequest();
        request.setModel(properties.getModel());
        request.setMessages(messages);
        request.setTemperature(0.3);
        request.setTools(tools);
        return doPost(request);
    }

    /**
     * 执行一次带重试的 POST，返回完整响应。
     */
    private ChatResponse doPost(ChatRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + properties.getApiKey());
        headers.set("Content-Type", "application/json");
        HttpEntity<ChatRequest> entity = new HttpEntity<>(request, headers);

        String url = properties.getBaseUrl() + "/chat/completions";
        RestClientException lastError = null;
        for (int attempt = 0; attempt <= properties.getMaxRetries(); attempt++) {
            try {
                ResponseEntity<ChatResponse> response =
                        restTemplate.postForEntity(url, entity, ChatResponse.class);
                ChatResponse body = response.getBody();
                if (body == null || body.getChoices().isEmpty()) {
                    throw new RestClientException("模型返回为空");
                }
                return body;
            } catch (RestClientException ex) {
                lastError = ex;
                log.warn("模型调用失败 attempt={} reason={}", attempt, ex.getMessage());
            }
        }
        throw new LlmCallException("模型调用失败，已重试" + properties.getMaxRetries() + "次", lastError);
    }
}
