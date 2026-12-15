package com.investlens.service;

import com.investlens.dto.BudgetResult;
import com.investlens.dto.FinancialProfile;
import com.investlens.dto.InvestmentAnalysis;
import com.investlens.dto.Projection;
import com.investlens.model.InvestmentProduct;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class RecommendationService {

    private static final int RISK_WEIGHT = 40;
    private static final int RISK_DISTANCE_PENALTY = 10;
    private static final int DOWNSIDE_WEIGHT = 30;
    private static final int GROWTH_WEIGHT = 20;
    private static final int LIQUIDITY_WEIGHT = 10;
    private static final double GROWTH_REFERENCE_PERCENT = 15.0;

    private static final String DISCLAIMER =
            "Educational scenarios only. Rates and platform examples are illustrative, not current offers. "
                    + "No guaranteed returns; taxes, fees and withdrawal penalties are excluded. "
                    + "Emergency savings warning is a budgeting heuristic.";

    private final BudgetService budgetService;
    private final ProductCatalog productCatalog;
    private final InvestmentCalculator investmentCalculator;

    public RecommendationService(BudgetService budgetService, ProductCatalog productCatalog,
                                 InvestmentCalculator investmentCalculator) {
        this.budgetService = budgetService;
        this.productCatalog = productCatalog;
        this.investmentCalculator = investmentCalculator;
    }

    public InvestmentAnalysis analyze(FinancialProfile profile) {
        BudgetResult budget = budgetService.analyze(profile);
        List<InvestmentAnalysis.Option> options = new ArrayList<>();
        List<InvestmentAnalysis.Excluded> excluded = new ArrayList<>();

        for (InvestmentProduct product : productCatalog.list()) {
            List<String> failures = eligibility(profile, budget, product);
            if (failures.isEmpty()) {
                options.add(buildOption(profile, budget, product));
            } else {
                excluded.add(new InvestmentAnalysis.Excluded(product.id(), failures));
            }
        }

        options.sort(Comparator.comparingInt(InvestmentAnalysis.Option::suitabilityScore)
                .reversed().thenComparing(option -> option.product().id()));
        return new InvestmentAnalysis(budget, options, excluded, DISCLAIMER);
    }

    private InvestmentAnalysis.Option buildOption(FinancialProfile profile, BudgetResult budget,
                                                   InvestmentProduct product) {
        BigDecimal contribution = budget.affordableInvestment();
        Projection adverse = investmentCalculator.monthly(contribution, profile.months(), product.adverseRate());
        Projection base = investmentCalculator.monthly(contribution, profile.months(), product.baseRate());
        Projection favorable = investmentCalculator.monthly(contribution, profile.months(), product.favorableRate());

        // Prototype suitability heuristic, not a statistically calibrated risk score.
        int risk = RISK_WEIGHT - RISK_DISTANCE_PENALTY
                * (profile.riskTolerance().level() - product.risk().level());
        double lossFraction = adverse.invested().signum() == 0 ? 0.0
                : Math.max(0.0, adverse.profitOrLoss().negate().doubleValue()
                        / adverse.invested().doubleValue());
        int downside = (int) Math.round(DOWNSIDE_WEIGHT * Math.max(0.0, 1.0 - lossFraction));
        int growth = (int) Math.round(GROWTH_WEIGHT * Math.min(1.0,
                Math.max(0.0, product.baseRate().doubleValue() / GROWTH_REFERENCE_PERCENT)));
        int liquidity = product.earlyWithdrawalPossible() ? LIQUIDITY_WEIGHT : 0;

        List<String> reasons = List.of(
                "Monthly amount and duration satisfy illustrative product constraints.",
                "Risk category is within the selected tolerance.",
                "Score components: risk " + risk + "/" + RISK_WEIGHT
                        + ", downside " + downside + "/" + DOWNSIDE_WEIGHT
                        + ", growth " + growth + "/" + GROWTH_WEIGHT
                        + ", liquidity " + liquidity + "/" + LIQUIDITY_WEIGHT + ".",
                "Early withdrawal may incur charges; confirm provider terms.");

        return new InvestmentAnalysis.Option(product, risk + downside + growth + liquidity,
                adverse, base, favorable, reasons);
    }

    private List<String> eligibility(FinancialProfile profile, BudgetResult budget,
                                     InvestmentProduct product) {
        List<String> reasons = new ArrayList<>();
        if (budget.affordableInvestment().compareTo(product.minimumMonthly()) < 0) {
            reasons.add("Monthly amount below minimum.");
        }
        if (profile.months() < product.minimumMonths() || profile.months() > product.maximumMonths()) {
            reasons.add("Duration outside modeled product range.");
        }
        if (product.risk().level() > profile.riskTolerance().level()) {
            reasons.add("Risk exceeds selected tolerance.");
        }
        if (profile.needsEarlyWithdrawal() && !product.earlyWithdrawalPossible()) {
            reasons.add("Early withdrawal unavailable.");
        }
        return reasons;
    }
}