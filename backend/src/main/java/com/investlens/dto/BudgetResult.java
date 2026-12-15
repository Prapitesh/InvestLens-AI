package com.investlens.dto;

import java.math.BigDecimal;

public record BudgetResult(BigDecimal surplus, BigDecimal affordableInvestment,
                           BigDecimal monthlyShortfall, BigDecimal emergencyCoverageMonths,
                           boolean reserveWarning) {}
