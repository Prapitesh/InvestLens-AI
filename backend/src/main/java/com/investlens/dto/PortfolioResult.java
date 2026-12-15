package com.investlens.dto;

import java.math.BigDecimal;
import java.util.List;

public record PortfolioResult(
        BigDecimal monthlyInvestment,
        BigDecimal unallocatedMonthly,
        List<Allocation> allocations,
        Projection adverse,
        Projection base,
        Projection favorable,
        String objective,
        String disclaimer
) {
    public PortfolioResult {
        allocations = List.copyOf(allocations);
    }

    public record Allocation(String productId, String productName, BigDecimal monthlyAmount,
                             BigDecimal weightPercent) {
    }
}