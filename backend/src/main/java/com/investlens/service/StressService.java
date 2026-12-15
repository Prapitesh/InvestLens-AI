package com.investlens.service;

import com.investlens.dto.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class StressService {
    private final BudgetService budgets;
    public StressService(BudgetService budgets) { this.budgets = budgets; }

    public record StressResult(BudgetResult baseline, BudgetResult stressed, BigDecimal adjustedSalary,
                               BigDecimal investmentReduction, BigDecimal emergencyExpense) {}

    public StressResult simulate(StressRequest request) {
        FinancialProfile p = request.profile();
        BigDecimal adjusted = p.salary().multiply(BigDecimal.ONE.subtract(
                request.salaryReductionPercent().movePointLeft(2))).setScale(2, RoundingMode.HALF_UP);
        FinancialProfile changed = new FinancialProfile(adjusted, p.expenses().add(request.emergencyExpense()),
                p.emi(), p.monthlyReserve(), p.emergencySavings(), p.desiredMonthlyInvestment(),
                p.months(), p.riskTolerance(), p.needsEarlyWithdrawal());
        BudgetResult before = budgets.analyze(p);
        BudgetResult after = budgets.analyze(changed);
        return new StressResult(before, after, adjusted,
                before.affordableInvestment().subtract(after.affordableInvestment()).max(BigDecimal.ZERO),
                request.emergencyExpense());
    }
}
