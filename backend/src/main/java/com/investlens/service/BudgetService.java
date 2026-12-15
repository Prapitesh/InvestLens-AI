package com.investlens.service;

import com.investlens.dto.BudgetResult;
import com.investlens.dto.FinancialProfile;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class BudgetService {
    public BudgetResult analyze(FinancialProfile p) {
        BigDecimal essential = p.expenses().add(p.emi());
        BigDecimal remaining = p.salary().subtract(essential).subtract(p.monthlyReserve());
        BigDecimal surplus = remaining.max(BigDecimal.ZERO);
        BigDecimal coverage = essential.signum() == 0 ? null :
                p.emergencySavings().divide(essential, 2, RoundingMode.DOWN);
        boolean warning = coverage != null && coverage.compareTo(BigDecimal.valueOf(3)) < 0;
        BigDecimal affordable = surplus.min(p.desiredMonthlyInvestment());
        return new BudgetResult(surplus, affordable, remaining.negate().max(BigDecimal.ZERO),
                coverage, warning);
    }
}
