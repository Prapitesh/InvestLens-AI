package com.investlens.service;

import com.investlens.dto.FinancialProfile;
import com.investlens.dto.RiskScenarioRequest;
import com.investlens.dto.RiskScenarioResult;
import com.investlens.model.InvestmentProduct;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class RiskScenarioService {

    private static final int PATHS = 1000;
    private static final long SEED = 42;
    private final ProductCatalog catalog;
    private final PortfolioService portfolio;

    public RiskScenarioService(ProductCatalog catalog, PortfolioService portfolio) {
        this.catalog = catalog;
        this.portfolio = portfolio;
    }

    public RiskScenarioResult simulate(RiskScenarioRequest request) {
        FinancialProfile profile = request.profile();
        Map<String, BigDecimal> weights = weights(request);
        List<InvestmentProduct> products = catalog.list();
        double annualReturn = 0;
        double crash = 0;
        double volatility = 0;
        for (InvestmentProduct product : products) {
            double weight = weights.getOrDefault(product.id(), BigDecimal.ZERO).doubleValue() / 100;
            annualReturn += weight * product.baseRate().doubleValue() / 100;
            crash += weight * switch (product.risk()) {
                case LOW -> 0.0;
                case MEDIUM -> 0.15;
                case HIGH -> 0.35;
            };
            volatility += weight * switch (product.risk()) {
                case LOW -> 0.0;
                case MEDIUM -> 0.10;
                case HIGH -> 0.20;
            };
        }

        double shock = switch (request.scenario()) {
            case RECESSION -> crash * 0.6;
            case MARKET_CRASH -> crash;
            default -> 0;
        };
        double salaryReduction = switch (request.scenario()) {
            case RECESSION, SALARY_REDUCTION -> 0.30;
            case JOB_LOSS -> 1.0;
            default -> 0.0;
        };
        double expense = request.scenario() == RiskScenarioRequest.Scenario.EMERGENCY_EXPENSE
                ? request.emergencyExpense().doubleValue() : 0;
        int disruption = Math.min(request.disruptionMonths(), profile.months());
        double inflation = request.annualInflation().doubleValue() / 100;
        double monthlyGrowth = Math.pow(1 + annualReturn, 1.0 / 12);
        double baseline = request.startingPortfolio().doubleValue();
        double value = baseline;

        double unitIndex = 1;
        double unitPeak = 1;
        double maxDrawdown = 0;
        Integer recovery = null;
        int shockMonth = shock > 0 ? 1 : 0;
        double cash = profile.emergencySavings().doubleValue();
        double contributed = 0;
        double unfunded = 0;
        List<RiskScenarioResult.Month> timeline = new ArrayList<>();
        double[] contributions = new double[profile.months()];
        double baselineContribution = affordable(profile, profile.salary().doubleValue(), 0);
        for (int month = 1; month <= profile.months(); month++) {
            double salary = profile.salary().doubleValue() * (month <= disruption ? 1 - salaryReduction : 1);
            double extra = month == 1 ? expense : 0;
            double essential = profile.expenses().doubleValue() + profile.emi().doubleValue() + extra;
            double deficit = Math.max(0, essential - salary);
            double fromCash = Math.min(cash, deficit);
            cash -= fromCash;
            double unpaid = deficit - fromCash;
            unfunded += unpaid;
            double contribution = affordable(profile, salary, extra);
            contributions[month - 1] = contribution;
            contributed += contribution;
            double factor = monthlyGrowth * (month == 1 ? 1 - shock : 1);
            value = value * factor + contribution;
            baseline = baseline * monthlyGrowth + baselineContribution;
            unitIndex *= factor;
            unitPeak = Math.max(unitPeak, unitIndex);
            double drawdown = 100 * (1 - unitIndex / unitPeak);
            maxDrawdown = Math.max(maxDrawdown, drawdown);
            if (shockMonth > 0 && recovery == null && unitIndex >= 1) {
                recovery = month - shockMonth;
            }

            timeline.add(new RiskScenarioResult.Month(month, round(salary), round(contribution),
                    round(value), round(value / Math.pow(1 + inflation, month / 12.0)),
                    round(cash), round(unpaid), round(drawdown)));
        }
        double[] outcomes = new double[PATHS];
        Random random = new Random(SEED);
        for (int path = 0; path < PATHS; path++) {
            double simulated = request.startingPortfolio().doubleValue();
            for (int month = 0; month < profile.months(); month++) {
                double factor = Math.exp(Math.log(monthlyGrowth) - volatility * volatility / 24
                        + volatility / Math.sqrt(12) * random.nextGaussian());
                simulated = simulated * factor * (month == 0 ? 1 - shock : 1) + contributions[month];
            }
            outcomes[path] = simulated;
        }
        Arrays.sort(outcomes);
        Map<String, Object> assumptions = new LinkedHashMap<>();
        assumptions.put("weightsPercent", weights);
        BigDecimal investedWeight = weights.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        assumptions.put("unallocatedCashWeightPercent", BigDecimal.valueOf(100).subtract(investedWeight));
        assumptions.put("allocationModel", "Fixed-weight blended return proxy including zero-return cash; not an execution plan. "
                + "Reduced contributions may fall below product minimums; verify actual terms before investing.");
        assumptions.put("allocationBasis", weights.isEmpty() ? "Unallocated cash; no eligible allocation" : "User weights or modeled proposed allocation");
        assumptions.put("annualReturnPercent", round(annualReturn * 100));
        assumptions.put("annualVolatilityPercent", round(volatility * 100));
        assumptions.put("oneTimeMarketShockPercent", round(shock * 100));
        assumptions.put("salaryReductionPercent", round(salaryReduction * 100));
        assumptions.put("disruptionMonths", disruption);
        assumptions.put("oneTimeEmergencyExpense", expense);
        assumptions.put("annualInflationPercent", request.annualInflation());
        assumptions.put("paths", PATHS);
        assumptions.put("seed", SEED);
        assumptions.put("cashTreatment", "Deficits consume emergency cash first; no forced portfolio sales or automatic reserve replenishment.");
        return new RiskScenarioResult("SIMULATED", request.scenario().name(), assumptions, timeline,
                round(contributed), round(value), round(value / Math.pow(1 + inflation, profile.months() / 12.0)),
                round(baseline), round(maxDrawdown), recovery, round(cash), round(unfunded),
                round(outcomes[99]), round(outcomes[499]), round(outcomes[899]),
                List.of("Salary disruption reduces contributions before investing.",
                        "Drawdown and recovery are calculated on a contribution-independent unit index.",
                        "P10/P50/P90 are simulated percentiles, not statistical confidence intervals or guaranteed returns."),
                List.of("Actual returns, correlations, salary recovery and inflation may differ.",
                        "Fees, taxes, default, liquidation and transaction costs are excluded."));
    }

    Map<String, BigDecimal> weights(RiskScenarioRequest request) {
        Map<String, BigDecimal> supplied = request.currentWeights();
        if (supplied != null && !supplied.isEmpty()) {
            if (supplied.size() > 4 || supplied.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .compareTo(BigDecimal.valueOf(100)) != 0
                    || !catalog.list().stream().map(InvestmentProduct::id).toList().containsAll(supplied.keySet())) {
                throw new IllegalArgumentException("Portfolio weights must total 100 and use known product IDs");
            }
            return Map.copyOf(supplied);
        }
        var allocation = portfolio.allocate(request.profile());
        if (allocation.allocations().isEmpty()) {
            return Map.of();
        }
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal total = allocation.monthlyInvestment().add(allocation.unallocatedMonthly());
        if (total.signum() <= 0) {
            return Map.of();
        }
        for (var item : allocation.allocations()) {
            BigDecimal weight = item.monthlyAmount().multiply(BigDecimal.valueOf(100))
                    .divide(total, 8, java.math.RoundingMode.DOWN);
            result.put(item.productId(), weight);
        }
        return result;
    }

    private double affordable(FinancialProfile profile, double salary, double extra) {
        return Math.min(profile.desiredMonthlyInvestment().doubleValue(), Math.max(0,
                salary - profile.expenses().doubleValue() - profile.emi().doubleValue()
                        - profile.monthlyReserve().doubleValue() - extra));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}