package com.investlens.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record StressRequest(@NotNull @Valid FinancialProfile profile,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal salaryReductionPercent,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal emergencyExpense) {}
