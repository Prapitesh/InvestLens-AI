package com.investlens.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

public record BenchmarkRequest(
        @NotNull @Valid FinancialProfile profile,
        @NotNull @DecimalMin("0") @DecimalMax("30") BigDecimal annualInflation,
        Map<String, @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal> currentWeights
) {
}