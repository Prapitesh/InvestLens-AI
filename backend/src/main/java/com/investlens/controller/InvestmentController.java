package com.investlens.controller;

import com.investlens.dto.BudgetResult;
import com.investlens.dto.CalculationRequest;
import com.investlens.dto.FinancialProfile;
import com.investlens.dto.InvestmentAnalysis;
import com.investlens.dto.Projection;
import com.investlens.dto.StressRequest;
import com.investlens.dto.StressResult;
import com.investlens.model.InvestmentProduct;
import com.investlens.service.BudgetService;
import com.investlens.service.DatabaseHealthService;
import com.investlens.service.InvestmentCalculator;
import com.investlens.service.ProductCatalog;
import com.investlens.service.RecommendationService;
import com.investlens.service.StressService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


@RestController
@RequestMapping("/api")
public class InvestmentController {

    private final BudgetService budgetService;
    private final DatabaseHealthService databaseHealthService;
    private final ProductCatalog productCatalog;
    private final RecommendationService recommendationService;
    private final StressService stressService;
    private final InvestmentCalculator investmentCalculator;

    public InvestmentController(BudgetService budgetService, ProductCatalog productCatalog,
                                RecommendationService recommendationService, StressService stressService,
                                InvestmentCalculator investmentCalculator, DatabaseHealthService databaseHealthService) {
        this.budgetService = budgetService;
        this.databaseHealthService = databaseHealthService;
        this.productCatalog = productCatalog;
        this.recommendationService = recommendationService;
        this.stressService = stressService;
        this.investmentCalculator = investmentCalculator;
    }

    @GetMapping("/health")
    public ResponseEntity<DatabaseHealthService.HealthResult> health() {
        DatabaseHealthService.HealthResult health = databaseHealthService.check();
        return "UP".equals(health.status()) ? ResponseEntity.ok(health)
                : ResponseEntity.status(503).body(health);
    }

    @GetMapping("/products")
    public List<InvestmentProduct> products() {
        return productCatalog.list();
    }

    @PostMapping("/budget")
    public BudgetResult budget(@Valid @RequestBody FinancialProfile profile) {
        return budgetService.analyze(profile);
    }

    @PostMapping("/recommendations")
    public InvestmentAnalysis recommend(@Valid @RequestBody FinancialProfile profile) {
        return recommendationService.analyze(profile);
    }

    @PostMapping("/stress")
    public StressResult stress(@Valid @RequestBody StressRequest request) {
        return stressService.simulate(request);
    }

    @PostMapping("/calculate")
    public Projection calculate(@Valid @RequestBody CalculationRequest request) {
        return request.lumpSum()
                ? investmentCalculator.lumpSum(request.amount(), request.months(), request.annualRate())
                : investmentCalculator.monthly(request.amount(), request.months(), request.annualRate());
    }
}