package com.investlens.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record WithdrawalRequest(
        @NotNull @DecimalMin("0") @DecimalMax("100000000") @Digits(integer = 9, fraction = 2)
        BigDecimal amount,
        @Min(1) @Max(360) int plannedMonths,
        @Min(1) @Max(360) int withdrawalMonth,
        @NotNull @DecimalMin(value = "-100", inclusive = false) @DecimalMax("100")
        @Digits(integer = 3, fraction = 4) BigDecimal annualRate,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
        BigDecimal withdrawalPenaltyPercent,
        boolean lumpSum
) {
}