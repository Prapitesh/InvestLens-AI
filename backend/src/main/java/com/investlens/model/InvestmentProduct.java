package com.investlens.model;

import java.math.BigDecimal;
import java.util.List;

public record InvestmentProduct(
        String id,
        String name,
        RiskLevel risk,
        BigDecimal minimumMonthly,
        int minimumMonths,
        int maximumMonths,
        boolean earlyWithdrawalPossible,
        BigDecimal baseRate,
        BigDecimal adverseRate,
        BigDecimal favorableRate,
        List<String> examplePlatforms
) {
    public InvestmentProduct {
        examplePlatforms = List.copyOf(examplePlatforms);
    }
}