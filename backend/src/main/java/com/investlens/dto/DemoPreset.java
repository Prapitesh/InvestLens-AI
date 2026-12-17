package com.investlens.dto;

import java.util.Map;
import java.math.BigDecimal;

public record DemoPreset(String id, String label, FinancialProfile profile,
                         BigDecimal startingPortfolio, Map<String, BigDecimal> currentWeights) {
}