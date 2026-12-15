package com.investlens.dto;

import com.investlens.model.RiskLevel;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record FinancialProfile(
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal salary,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal expenses,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal emi,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal monthlyReserve,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal emergencySavings,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal desiredMonthlyInvestment,
        @Min(1) @Max(360) int months,
        @NotNull RiskLevel riskTolerance,
        boolean needsEarlyWithdrawal
) {}
