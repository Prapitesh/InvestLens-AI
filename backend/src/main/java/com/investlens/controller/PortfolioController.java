package com.investlens.controller;

import com.investlens.dto.PortfolioRequest;
import com.investlens.dto.PortfolioResult;
import com.investlens.service.PortfolioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @PostMapping("/allocate")
    public PortfolioResult allocate(@Valid @RequestBody PortfolioRequest request) {
        return portfolioService.allocate(request.profile());
    }
}