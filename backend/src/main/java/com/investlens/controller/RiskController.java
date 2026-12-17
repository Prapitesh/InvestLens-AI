package com.investlens.controller;

import com.investlens.dto.HistoricalRiskRequest;
import com.investlens.dto.HistoricalRiskResult;
import com.investlens.dto.RiskScenarioRequest;
import com.investlens.dto.RiskScenarioResult;
import com.investlens.service.HistoricalRiskService;
import com.investlens.service.RiskScenarioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;



@RestController
@RequestMapping("/api/risk")
public class RiskController {

    private final RiskScenarioService scenarios;
    private final HistoricalRiskService historical;

    public RiskController(RiskScenarioService scenarios, HistoricalRiskService historical) {
        this.scenarios = scenarios;
        this.historical = historical;
    }

    @PostMapping("/scenario")
    public RiskScenarioResult scenario(@Valid @RequestBody RiskScenarioRequest request) {
        return scenarios.simulate(request);
    }

    @PostMapping("/historical")
    public HistoricalRiskResult historical(@Valid @RequestBody HistoricalRiskRequest request) {
        return historical.analyze(request);
    }
}