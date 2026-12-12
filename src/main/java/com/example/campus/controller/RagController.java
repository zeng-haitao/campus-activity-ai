package com.example.campus.controller;

import com.example.campus.rag.RagAnswer;
import com.example.campus.rag.RagService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

/**
 * RAG 问答接口，提供从问题到带出处回答的入口。
 */
@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/ask")
    public RagAnswer ask(@Valid @RequestBody AskRequest request) {
        return ragService.answer(request.getQuestion());
    }

    /**
     * 问答请求体。
     */
    public static class AskRequest {

        @NotBlank(message = "问题不能为空")
        private String question;

        public String getQuestion() {
            return question;
        }

        public void setQuestion(String question) {
            this.question = question;
        }
    }
}
