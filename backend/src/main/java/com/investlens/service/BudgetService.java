package com.investlens.service;

import com.investlens.dto.BudgetResult;
import com.investlens.dto.FinancialProfile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class BudgetService {

    private static final BigDecimal MINIMUM_EMERGENCY_COVERAGE = BigDecimal.valueOf(3);

    public BudgetResult analyze(FinancialProfile profile) {
        return analyze(profile, BigDecimal.ZERO);
    }

    // A one-time expense affects this month's cash flow, not normal monthly living costs.
    BudgetResult analyze(FinancialProfile profile, BigDecimal oneTimeExpense) {
        BigDecimal essentialExpenses = profile.expenses().add(profile.emi());
        BigDecimal remaining = profile.salary()
                .subtract(essentialExpenses)
                .subtract(profile.monthlyReserve())
                .subtract(oneTimeExpense);
        BigDecimal surplus = remaining.max(BigDecimal.ZERO);
        BigDecimal coverage = essentialExpenses.signum() == 0 ? null
                : profile.emergencySavings().divide(essentialExpenses, 2, RoundingMode.DOWN);
        boolean warning = coverage != null && coverage.compareTo(MINIMUM_EMERGENCY_COVERAGE) < 0;
        BigDecimal affordable = surplus.min(profile.desiredMonthlyInvestment());
        return new BudgetResult(surplus, affordable, remaining.negate().max(BigDecimal.ZERO), coverage, warning);
    }
}