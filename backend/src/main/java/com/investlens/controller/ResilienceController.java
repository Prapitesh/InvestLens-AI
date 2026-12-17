package com.investlens.controller;

import com.investlens.dto.ResilienceRequest;
import com.investlens.dto.ResilienceResult;
import com.investlens.service.ResilienceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/risk")
public class ResilienceController {
    private final ResilienceService resilience;

    public ResilienceController(ResilienceService resilience) {
        this.resilience = resilience;
    }

    @PostMapping("/resilience")
    public ResilienceResult analyze(@Valid @RequestBody ResilienceRequest request) {
        return resilience.analyze(request);
    }
}
