package com.investlens.dto;

import java.util.List;
import java.util.Map;

public record RiskScenarioResult(
        String evidenceType,
        String scenario,
        Map<String, Object> assumptions,
        List<Month> timeline,
        double totalContributions,
        double finalPortfolio,
        double realFinalPortfolio,
        double baselineFinalPortfolio,
        double maximumDrawdownPercent,
        Integer recoveryMonths,
        double remainingEmergencySavings,
        double unfundedExpenses,
        double nominalP10,
        double nominalP50,
        double nominalP90,
        List<String> reasons,
        List<String> invalidators
) {
    public record Month(int month, double salary, double contribution, double portfolio,
                        double inflationAdjustedPortfolio, double emergencySavings,
                        double unfundedExpense, double drawdownPercent) {
    }
}