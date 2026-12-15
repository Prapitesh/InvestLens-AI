package com.investlens.controller;

import com.investlens.dto.SimulationRequest;
import com.investlens.dto.SimulationResult;
import com.investlens.dto.WithdrawalRequest;
import com.investlens.dto.WithdrawalResult;
import com.investlens.service.MonteCarloService;
import com.investlens.service.WithdrawalService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/simulations")
public class SimulationController {

    private final MonteCarloService monteCarloService;
    private final WithdrawalService withdrawalService;

    public SimulationController(MonteCarloService monteCarloService, WithdrawalService withdrawalService) {
        this.monteCarloService = monteCarloService;
        this.withdrawalService = withdrawalService;
    }

    @PostMapping("/monte-carlo")
    public SimulationResult monteCarlo(@Valid @RequestBody SimulationRequest request) {
        return monteCarloService.simulate(request);
    }

    @PostMapping("/withdrawal")
    public WithdrawalResult withdrawal(@Valid @RequestBody WithdrawalRequest request) {
        return withdrawalService.simulate(request);
    }
}