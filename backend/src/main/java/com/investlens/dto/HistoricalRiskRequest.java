package com.investlens.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record HistoricalRiskRequest(
        @NotBlank @Size(max = 160) String source,
        @NotBlank @Size(max = 500) String sourceUrl,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @Size(min = 20, max = 10000) List<@NotNull Double> dailyReturnsPercent
) {
}