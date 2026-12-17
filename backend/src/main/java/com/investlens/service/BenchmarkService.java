package com.investlens.service;

import com.investlens.dto.BenchmarkRequest;
import com.investlens.dto.BenchmarkResult;
import com.investlens.dto.FinancialProfile;
import com.investlens.model.InvestmentProduct;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BenchmarkService {

    private final PortfolioService portfolio;
    private final RecommendationService recommendations;
    private final ProductCatalog catalog;
    private final InvestmentCalculator calculator;

    public BenchmarkService(PortfolioService portfolio, RecommendationService recommendations,
                            ProductCatalog catalog, InvestmentCalculator calculator) {
        this.portfolio = portfolio;
        this.recommendations = recommendations;
        this.catalog = catalog;
        this.calculator = calculator;
    }

    public BenchmarkResult compare(BenchmarkRequest request) {
        FinancialProfile profile = request.profile();
        var analysis = recommendations.analyze(profile);
        var proposed = portfolio.allocate(profile);
        BigDecimal budget = analysis.budget().affordableInvestment();
        List<InvestmentProduct> products = catalog.list();
        List<InvestmentProduct> eligible = analysis.eligible().stream().map(item -> item.product()).toList();
        double inflation = request.annualInflation().doubleValue();
        Map<String, BigDecimal> recommended = new LinkedHashMap<>();
        proposed.allocations().forEach(item -> recommended.put(item.productId(), item.monthlyAmount()));
        Map<String, BigDecimal> equal = new LinkedHashMap<>();
        if (!eligible.isEmpty()) {
            BigDecimal share = budget.divide(BigDecimal.valueOf(eligible.size()), 2, RoundingMode.DOWN);
            eligible.forEach(product -> equal.put(product.id(), share));
        }
        Map<String, BigDecimal> low = eligible.stream()
                .filter(product -> product.risk().level() == 0)
                .findFirst().map(product -> Map.of(product.id(), budget)).orElse(Map.of());
        Map<String, BigDecimal> current = new LinkedHashMap<>();
        boolean hasCurrent = request.currentWeights() != null && !request.currentWeights().isEmpty();
        if (hasCurrent) {
            var weights = request.currentWeights();
            if (!products.stream().map(InvestmentProduct::id).toList().containsAll(weights.keySet())
                    || weights.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .compareTo(BigDecimal.valueOf(100)) != 0) {
                throw new IllegalArgumentException("Current portfolio weights must total 100 and use known IDs");
            }
            weights.forEach((id, weight) -> current.put(id, budget.multiply(weight)
                    .movePointLeft(2).setScale(2, RoundingMode.DOWN)));
        }
        List<BenchmarkResult.Comparison> comparisons = List.of(
                comparison("RECOMMENDED", recommended, budget, profile, inflation, products, true),
                comparison("EQUAL_WEIGHT", equal, budget, profile, inflation, products, !eligible.isEmpty()),
                comparison("CURRENT", current, budget, profile, inflation, products, hasCurrent),
                comparison("LOW_RISK", low, budget, profile, inflation, products, !low.isEmpty()));
        List<BenchmarkResult.Change> changes = new ArrayList<>();
        if (hasCurrent) {
            for (InvestmentProduct product : products) {
                BigDecimal before = current.getOrDefault(product.id(), BigDecimal.ZERO);
                BigDecimal after = recommended.getOrDefault(product.id(), BigDecimal.ZERO);
                BigDecimal delta = after.subtract(before);
                if (delta.signum() != 0) {
                    double impact = calculator.monthly(delta.abs(), profile.months(), product.baseRate())
                            .finalValue().doubleValue() * delta.signum();
                    changes.add(new BenchmarkResult.Change(product.id(), money(before), money(after),
                            money(delta), round(impact), "Monthly contribution adjustment to fit the modeled objective and risk limits; not an execution order."));
                }
            }
        }
        List<BenchmarkResult.Sensitivity> sensitivity = new ArrayList<>();
        for (double shift : new double[]{-2, 0, 2}) {
            sensitivity.add(sensitivity("Annual return shift (percentage points)", shift, budget,
                    recommended, products, profile.months(), inflation, shift));
        }
        for (double rate : new double[]{Math.max(0, inflation - 2), inflation + 2}) {
            sensitivity.add(sensitivity("Annual inflation (%)", rate, budget, recommended,
                    products, profile.months(), rate, 0));
        }
        for (double shift : new double[]{-20, 20}) {
            double salary = profile.salary().doubleValue() * (1 + shift / 100);
            BigDecimal adjusted = BigDecimal.valueOf(Math.max(0, Math.min(profile.desiredMonthlyInvestment().doubleValue(),
                    salary - profile.expenses().doubleValue() - profile.emi().doubleValue()
                            - profile.monthlyReserve().doubleValue()))).setScale(2, RoundingMode.DOWN);
            Map<String, BigDecimal> scaled = new LinkedHashMap<>();
            if (budget.signum() > 0) {
                recommended.forEach((id, amount) -> scaled.put(id, amount.multiply(adjusted)
                        .divide(budget, 2, RoundingMode.DOWN)));
            }
            sensitivity.add(sensitivity("Salary change (%)", shift, adjusted, scaled,
                    products, profile.months(), inflation, 0));
        }
        Map<String, Object> assumptions = Map.of("monthlyBudget", budget,
                "months", profile.months(), "annualInflationPercent", inflation,
                "productRates", products.stream().map(product -> Map.of("id", product.id(),
                        "base", product.baseRate(), "adverse", product.adverseRate(),
                        "favorable", product.favorableRate())).toList(),
                "cashReturnPercent", 0, "contributionTiming", "Month end",
                "comparisonBasis", "Same monthly affordable budget; unallocated cash earns zero; no starting holdings.",
                "sensitivityMethod", "One factor changes at a time. Salary sensitivity scales the proposed contribution weights; no reoptimization.");
        return new BenchmarkResult("SIMULATED", money(budget), comparisons, changes, sensitivity, assumptions,
                List.of(proposed.objective(), "Equal-weight uses eligible products; low-risk uses eligible recurring deposits.",
                        "Current portfolio requires user-entered allocation weights; no holdings are assumed."),
                List.of("Actual returns, inflation, salary and product costs may differ.",
                        "Benchmark allocations may not satisfy all minimum contribution or risk constraints.",
                        "No historical covariance or tax assumptions; proposed changes concern future contributions, not actual trades."));
    }

    private BenchmarkResult.Comparison comparison(String name, Map<String, BigDecimal> allocation,
                                                 BigDecimal budget, FinancialProfile profile, double inflation,
                                                 List<InvestmentProduct> products, boolean available) {
        Map<String, Double> display = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        BigDecimal total = allocation.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        double unallocated = money(budget.subtract(total));
        double base = unallocated * profile.months();
        double adverse = base;
        double favorable = base;
        for (InvestmentProduct product : products) {
            BigDecimal amount = allocation.getOrDefault(product.id(), BigDecimal.ZERO);
            if (amount.signum() == 0) {
                continue;
            }
            display.put(product.id(), money(amount));
            if (amount.compareTo(product.minimumMonthly()) < 0 || product.risk().level() > profile.riskTolerance().level()
                    || profile.months() < product.minimumMonths() || profile.months() > product.maximumMonths()) {
                warnings.add(product.id() + " may not meet product minimum, duration or risk preference.");
            }
            base += calculator.monthly(amount, profile.months(), product.baseRate()).finalValue().doubleValue();
            adverse += calculator.monthly(amount, profile.months(), product.adverseRate()).finalValue().doubleValue();
            favorable += calculator.monthly(amount, profile.months(), product.favorableRate()).finalValue().doubleValue();
        }
        if (!available) {
            warnings.add("Unavailable: no eligible product or current weights not supplied.");
        }
        return new BenchmarkResult.Comparison(name, available, display, unallocated,
                round(base), round(adverse), round(favorable),
                round(base / Math.pow(1 + inflation / 100, profile.months() / 12.0)), warnings);
    }

    private BenchmarkResult.Sensitivity sensitivity(String assumption, double value, BigDecimal budget,
                                                    Map<String, BigDecimal> allocation, List<InvestmentProduct> products,
                                                    int months, double inflation, double returnShift) {
        BigDecimal total = allocation.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        double nominal = money(budget.subtract(total)) * months;
        for (InvestmentProduct product : products) {
            BigDecimal amount = allocation.getOrDefault(product.id(), BigDecimal.ZERO);
            nominal += calculator.monthly(amount, months, product.baseRate().add(BigDecimal.valueOf(returnShift)))
                    .finalValue().doubleValue();
        }
        return new BenchmarkResult.Sensitivity(assumption, value, money(budget), round(nominal),
                round(nominal / Math.pow(1 + inflation / 100, months / 12.0)));
    }

    private double money(BigDecimal value) {
        return round(value.doubleValue());
    }

    private double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}