package com.example.campus.controller;

import com.example.campus.generator.GenerationInput;
import com.example.campus.generator.GenerationResult;
import com.example.campus.generator.PlanGenerationService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 核心 AI 能力接口：按活动表单生成结构化活动方案。
 */
@RestController
@RequestMapping("/api/generate")
public class GenerationController {

    private final PlanGenerationService planGenerationService;

    public GenerationController(PlanGenerationService planGenerationService) {
        this.planGenerationService = planGenerationService;
    }

    @PostMapping
    public GenerationResult generate(@Valid @RequestBody GenerationInput input,
                                     @RequestParam(defaultValue = "V2") String version) {
        return planGenerationService.generate(input, version, null);
    }
}
