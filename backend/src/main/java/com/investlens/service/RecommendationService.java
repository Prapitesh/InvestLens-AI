package com.investlens.service;

import com.investlens.dto.*;
import com.investlens.model.InvestmentProduct;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class RecommendationService {
    private final BudgetService budgets;
    private final ProductCatalog catalog;
    private final InvestmentCalculator calculator;

    public RecommendationService(BudgetService budgets, ProductCatalog catalog,
                                 InvestmentCalculator calculator) {
        this.budgets = budgets;
        this.catalog = catalog;
        this.calculator = calculator;
    }

    public InvestmentAnalysis analyze(FinancialProfile p) {
        BudgetResult budget = budgets.analyze(p);
        List<InvestmentAnalysis.Option> options = new ArrayList<>();
        List<InvestmentAnalysis.Excluded> excluded = new ArrayList<>();

        for (InvestmentProduct product : catalog.list()) {
            List<String> failures = eligibility(p, budget, product);
            if (!failures.isEmpty()) {
                excluded.add(new InvestmentAnalysis.Excluded(product.id(), failures));
                continue;
            }
            BigDecimal contribution = budget.affordableInvestment();
            Projection adverse = calculator.monthly(contribution, p.months(), product.adverseRate());
            Projection base = calculator.monthly(contribution, p.months(), product.baseRate());
            Projection favorable = calculator.monthly(contribution, p.months(), product.favorableRate());
            // Transparent prototype scoring: risk fit 40, downside 30, growth 20, liquidity 10.
            int risk = 40 - 10 * (p.riskTolerance().ordinal() - product.risk().ordinal());
            double lossFraction = Math.max(0, adverse.profitOrLoss().negate().doubleValue()
                    / adverse.invested().doubleValue());
            int downside = (int) Math.round(30 * Math.max(0, 1 - lossFraction));
            int growth = (int) Math.round(20 * Math.min(1, Math.max(0,
                    product.baseRate().doubleValue() / 15)));
            int liquidity = product.earlyWithdrawalPossible() ? 10 : 0;
            options.add(new InvestmentAnalysis.Option(product, risk + downside + growth + liquidity,
                    adverse, base, favorable, List.of(
                    "Monthly amount and duration satisfy illustrative product constraints.",
                    "Risk category is within the selected tolerance.",
                    "Score components: risk " + risk + "/40, downside " + downside
                            + "/30, growth " + growth + "/20, liquidity " + liquidity + "/10.",
                    "Early withdrawal may incur charges; confirm provider terms.")));
        }
        options.sort(Comparator.comparingInt(InvestmentAnalysis.Option::suitabilityScore).reversed()
                .thenComparing(o -> o.product().id()));
        return new InvestmentAnalysis(budget, List.copyOf(options), List.copyOf(excluded),
                "Educational scenarios only. Rates and platform examples are illustrative, not current offers. "
                        + "No guaranteed returns; taxes, fees and withdrawal penalties are excluded. "
                        + "Emergency savings warning is a budgeting heuristic.");
    }

    private List<String> eligibility(FinancialProfile p, BudgetResult b, InvestmentProduct product) {
        List<String> reasons = new ArrayList<>();
        if (b.affordableInvestment().compareTo(product.minimumMonthly()) < 0)
            reasons.add("Monthly amount below minimum.");
        if (p.months() < product.minimumMonths() || p.months() > product.maximumMonths())
            reasons.add("Duration outside modeled product range.");
        if (product.risk().ordinal() > p.riskTolerance().ordinal())
            reasons.add("Risk exceeds selected tolerance.");
        if (p.needsEarlyWithdrawal() && !product.earlyWithdrawalPossible())
            reasons.add("Early withdrawal unavailable.");
        return reasons;
    }
}
