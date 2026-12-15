package com.investlens.controller;

import com.investlens.dto.AiExplanationRequest;
import com.investlens.dto.AiExplanationResult;
import com.investlens.service.AiExplanationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiExplanationService explanationService;

    public AiController(AiExplanationService explanationService) {
        this.explanationService = explanationService;
    }

    @PostMapping("/explain")
    public AiExplanationResult explain(@Valid @RequestBody AiExplanationRequest request) {
        return explanationService.explain(request);
    }
}