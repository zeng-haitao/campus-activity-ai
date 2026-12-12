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
                String content = body.getChoices().get(0).getMessage().getContent();
                log.info("模型调用成功 attempt={} length={}", attempt, content.length());
                return content;
            } catch (RestClientException ex) {
                lastError = ex;
                log.warn("模型调用失败 attempt={} reason={}", attempt, ex.getMessage());
            }
        }
        throw new LlmCallException("模型调用失败，已重试" + properties.getMaxRetries() + "次", lastError);
    }
}
