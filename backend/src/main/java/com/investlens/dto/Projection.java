package com.investlens.dto;

import java.math.BigDecimal;

public record Projection(
        BigDecimal invested,
        BigDecimal finalValue,
        BigDecimal profitOrLoss
) {
}