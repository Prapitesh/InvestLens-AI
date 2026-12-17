package com.investlens.dto;

import java.time.LocalDate;

public record HistoricalRiskResult(
        String evidenceType, String source, String sourceUrl, LocalDate startDate, LocalDate endDate,
        int observations, double dailyVar95Percent, double dailyCvar95Percent, double maximumDrawdownPercent,
        double cumulativeReturnPercent, int rollingWindow, int backtestDays, int varExceedances,
        Double exceedanceRatePercent, String assumption
) {
}