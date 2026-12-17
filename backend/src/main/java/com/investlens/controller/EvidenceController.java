package com.investlens.controller;

import com.investlens.dto.AiExplanationRequest;
import com.investlens.dto.EvidenceAnswer;
import com.investlens.service.EvidenceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class EvidenceController {

    private final EvidenceService evidence;

    public EvidenceController(EvidenceService evidence) {
        this.evidence = evidence;
    }

    @PostMapping("/evidence")
    public EvidenceAnswer evidence(@Valid @RequestBody AiExplanationRequest request) {
        return evidence.answer(request.profile(), request.question());
    }
}