package com.investlens.dto;

import java.math.BigDecimal;

public record WithdrawalResult(
        Projection plannedProjection,
        Projection earlyProjection,
        BigDecimal illustrativePenalty,
        BigDecimal netWithdrawal,
        BigDecimal netProfitOrLoss,
        String assumption
) {
}