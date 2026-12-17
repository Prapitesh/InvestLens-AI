package com.investlens.dto;

import java.math.BigDecimal;
import java.util.List;

public record ResilienceResult(
        boolean liquidityCovered,
        boolean portfolioFloorMet,
        BigDecimal remainingCash,
        BigDecimal unfundedExpenses,
        Integer firstUnfundedMonth,
        int maximumCoveredMonths,
        BigDecimal maximumIncomeLossPercent,
        BigDecimal additionalCashNeeded,
        BigDecimal minimumMonthlyExpenseCut,
        BigDecimal stressedPortfolio,
        BigDecimal portfolioFloorGap,
        BigDecimal maximumMarketLossPercent,
        List<Month> timeline,
        List<Integer> heatmapDurations,
        List<HeatmapRow> heatmap,
        String methodology
) {
    public record Month(int month, BigDecimal income, BigDecimal obligations,
                        BigDecimal remainingCash, BigDecimal unfundedExpenses) {
    }

    public record HeatmapRow(int incomeLossPercent, List<Cell> cells) {
    }

    public record Cell(int months, BigDecimal remainingCash, BigDecimal unfundedExpenses, String status) {
    }
}
