package com.investlens.service;

import com.investlens.dto.FinancialProfile;
import com.investlens.dto.InvestmentAnalysis;
import com.investlens.dto.PortfolioResult;
import com.investlens.dto.Projection;
import com.investlens.model.InvestmentProduct;
import com.investlens.model.RiskLevel;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class PortfolioService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final String DISCLAIMER = "Educational allocation only. "
            + "The score is a prototype heuristic; it does not estimate correlations or actual market risk. "
            + "All product terms and returns are illustrative. Taxes and fees are excluded.";

    private final RecommendationService recommendations;
    private final InvestmentCalculator calculator;

    public PortfolioService(RecommendationService recommendations, InvestmentCalculator calculator) {
        this.recommendations = recommendations;
        this.calculator = calculator;
    }

    public PortfolioResult allocate(FinancialProfile profile) {
        InvestmentAnalysis analysis = recommendations.analyze(profile);
        BigDecimal budget = analysis.budget().affordableInvestment().setScale(2, RoundingMode.DOWN);
        List<InvestmentProduct> products = analysis.eligible().stream()
                .map(InvestmentAnalysis.Option::product).toList();

        // Search allocations across the best four eligible products in 10% steps.
        // Amounts are rounded down to cents. Unallocated cash is allowed.
        List<InvestmentProduct> candidates = products.stream().limit(4).toList();
        Candidate best = search(candidates, budget, profile, 0, 10, new ArrayList<>(), null);
        if (best == null || best.allocations().isEmpty()) {
            Projection empty = new Projection(ZERO, ZERO, ZERO);
            return new PortfolioResult(ZERO, budget, List.of(), empty, empty, empty,
                    "No eligible allocation meets minimum contribution and risk limits.", DISCLAIMER);
        }
        return result(best, budget, profile, candidates);
    }

    private Candidate search(List<InvestmentProduct> products, BigDecimal budget, FinancialProfile profile,
                             int index, int remainingSteps, List<PortfolioResult.Allocation> allocations,
                             Candidate best) {
        if (index == products.size()) {
            if (allocations.isEmpty()) {
                return best;
            }
            Candidate candidate = evaluate(products, allocations, profile);
            if (candidate != null && (best == null || candidate.score() > best.score())) {
                return candidate;
            }
            return best;
        }

        InvestmentProduct product = products.get(index);
        int cap = product.risk() == RiskLevel.HIGH ? 5 : 10;
        for (int steps = 0; steps <= Math.min(remainingSteps, cap); steps++) {
            BigDecimal amount = budget.multiply(BigDecimal.valueOf(steps)).movePointLeft(1)
                    .setScale(2, RoundingMode.DOWN);
            if (steps > 0 && amount.compareTo(product.minimumMonthly()) < 0) {
                continue;
            }
            if (steps > 0) {
                allocations.add(new PortfolioResult.Allocation(product.id(), product.name(),
                        amount, BigDecimal.valueOf(steps * 10L)));
            }
            best = search(products, budget, profile, index + 1, remainingSteps - steps, allocations, best);
            if (steps > 0) {
                allocations.removeLast();
            }
        }
        return best;
    }

    private Candidate evaluate(List<InvestmentProduct> products, List<PortfolioResult.Allocation> allocations,
                               FinancialProfile profile) {
        BigDecimal investedMonthly = ZERO;
        BigDecimal riskWeighted = ZERO;
        BigDecimal expectedGain = ZERO;
        BigDecimal adverseGain = ZERO;
        for (PortfolioResult.Allocation allocation : allocations) {
            InvestmentProduct product = find(products, allocation.productId());
            BigDecimal amount = allocation.monthlyAmount();
            investedMonthly = investedMonthly.add(amount);
            riskWeighted = riskWeighted.add(amount.multiply(BigDecimal.valueOf(product.risk().level())));
            expectedGain = expectedGain.add(amount.multiply(product.baseRate()));
            adverseGain = adverseGain.add(amount.multiply(product.adverseRate()));
        }

        // A high tolerance still does not require taking high risk. Limit average risk.
        BigDecimal maxRisk = switch (profile.riskTolerance()) {
            case LOW -> ZERO;
            case MEDIUM -> BigDecimal.ONE;
            case HIGH -> new BigDecimal("1.5");
        };
        if (riskWeighted.compareTo(investedMonthly.multiply(maxRisk)) > 0) {
            return null;
        }

        // Score uses illustrative annual rates, with a stronger downside emphasis for low tolerance.
        double downsideWeight = switch (profile.riskTolerance()) {
            case LOW -> 0.8;
            case MEDIUM -> 0.5;
            case HIGH -> 0.25;
        };
        double score = expectedGain.doubleValue() * (1 - downsideWeight)
                + adverseGain.doubleValue() * downsideWeight;
        return new Candidate(List.copyOf(allocations), score);
    }

    private PortfolioResult result(Candidate candidate, BigDecimal budget, FinancialProfile profile,
                                   List<InvestmentProduct> products) {
        Projection adverse = empty();
        Projection base = empty();
        Projection favorable = empty();
        BigDecimal allocated = ZERO;

        for (PortfolioResult.Allocation allocation : candidate.allocations()) {
            InvestmentProduct product = find(products, allocation.productId());
            BigDecimal amount = allocation.monthlyAmount();
            allocated = allocated.add(amount);
            adverse = add(adverse, calculator.monthly(amount, profile.months(), product.adverseRate()));
            base = add(base, calculator.monthly(amount, profile.months(), product.baseRate()));
            favorable = add(favorable, calculator.monthly(amount, profile.months(), product.favorableRate()));
        }

        List<PortfolioResult.Allocation> actualWeights = candidate.allocations().stream()
                .map(item -> new PortfolioResult.Allocation(item.productId(), item.productName(),
                        item.monthlyAmount(), budget.signum() == 0 ? ZERO : item.monthlyAmount()
                        .multiply(HUNDRED).divide(budget, 2, RoundingMode.HALF_UP)))
                .toList();
        return new PortfolioResult(allocated, budget.subtract(allocated), actualWeights,
                adverse, base, favorable,
                "Grid search: maximize blended illustrative base/adverse return subject to contribution and risk caps.",
                DISCLAIMER);
    }

    private InvestmentProduct find(List<InvestmentProduct> products, String id) {
        return products.stream().filter(product -> product.id().equals(id)).findFirst().orElseThrow();
    }

    private Projection empty() {
        return new Projection(ZERO, ZERO, ZERO);
    }

    private Projection add(Projection first, Projection second) {
        return new Projection(first.invested().add(second.invested()),
                first.finalValue().add(second.finalValue()), first.profitOrLoss().add(second.profitOrLoss()));
    }

    private record Candidate(List<PortfolioResult.Allocation> allocations, double score) {
    }
}