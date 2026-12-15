package com.investlens.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SimulationRequest(
        @NotNull @DecimalMin("0") @DecimalMax("100000000") @Digits(integer = 9, fraction = 2)
        BigDecimal amount,
        @Min(1) @Max(360) int months,
        boolean lumpSum,
        @NotNull @DecimalMin("-50") @DecimalMax("50") @Digits(integer = 2, fraction = 4)
        BigDecimal expectedAnnualReturn,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
        BigDecimal annualVolatility,
        @NotNull @DecimalMin("0") @DecimalMax("30") @Digits(integer = 2, fraction = 4)
        BigDecimal annualInflation,
        @NotNull @DecimalMin("0") @DecimalMax("1000000000") @Digits(integer = 10, fraction = 2)
        BigDecimal goalInTodaysMoney,
        Long seed
) {
}