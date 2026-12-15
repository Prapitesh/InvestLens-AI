package com.investlens.dto;

import java.math.BigDecimal;

public record SimulationResult(
        int paths,
        long seed,
        BigDecimal invested,
        BigDecimal nominalP10,
        BigDecimal nominalMedian,
        BigDecimal nominalP90,
        BigDecimal realMedian,
        BigDecimal futureNominalGoal,
        BigDecimal nominalLossProbabilityPercent,
        BigDecimal goalAchievementProbabilityPercent,
        String assumption
) {
}