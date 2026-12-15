package com.investlens.controller;

import com.investlens.dto.*;
import com.investlens.model.InvestmentProduct;
import com.investlens.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class InvestmentController {
    private final BudgetService budgets;
    private final ProductCatalog catalog;
    private final RecommendationService recommendations;
    private final StressService stress;
    private final InvestmentCalculator calculator;

    public InvestmentController(BudgetService budgets, ProductCatalog catalog,
            RecommendationService recommendations, StressService stress, InvestmentCalculator calculator) {
        this.budgets = budgets; this.catalog = catalog; this.recommendations = recommendations;
        this.stress = stress; this.calculator = calculator;
    }
    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "UP"); }

    @GetMapping("/products")
    public List<InvestmentProduct> products() { return catalog.list(); }

    @PostMapping("/budget")
    public BudgetResult budget(@Valid @RequestBody FinancialProfile profile) { return budgets.analyze(profile); }

    @PostMapping("/recommendations")
    public InvestmentAnalysis recommend(@Valid @RequestBody FinancialProfile profile) {
        return recommendations.analyze(profile);
    }

    @PostMapping("/stress")
    public StressService.StressResult stress(@Valid @RequestBody StressRequest request) {
        return stress.simulate(request);
    }

    public record CalculationRequest(@NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal amount,
          @Min(1) @Max(360) int months,
          @NotNull @DecimalMin(value="-100", inclusive=false) @DecimalMax("100") BigDecimal annualRate,
          boolean lumpSum) {}

    @PostMapping("/calculate")
    public Projection calculate(@Valid @RequestBody CalculationRequest request) {
        return request.lumpSum() ? calculator.lumpSum(request.amount(), request.months(), request.annualRate())
                : calculator.monthly(request.amount(), request.months(), request.annualRate());
    }
}
