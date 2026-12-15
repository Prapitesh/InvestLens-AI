package com.investlens.dto;

import java.math.BigDecimal;

public record StressResult(
        BudgetResult baseline,
        BudgetResult stressed,
        BigDecimal adjustedSalary,
        BigDecimal investmentReduction,
        BigDecimal emergencyExpense
) {
}