package com.investlens.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

public record RiskScenarioRequest(
        @NotNull @Valid FinancialProfile profile,
        @NotNull Scenario scenario,
        @NotNull @DecimalMin("0") @DecimalMax("1000000000") BigDecimal startingPortfolio,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal emergencyExpense,
        @Min(1) @Max(24) int disruptionMonths,
        @NotNull @DecimalMin("0") @DecimalMax("30") BigDecimal annualInflation,
        Map<String, @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal> currentWeights
) {
    public enum Scenario {
        BASELINE, RECESSION, MARKET_CRASH, JOB_LOSS, SALARY_REDUCTION, EMERGENCY_EXPENSE
    }
}