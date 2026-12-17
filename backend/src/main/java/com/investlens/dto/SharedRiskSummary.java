package com.investlens.dto;

import java.time.Instant;

public record SharedRiskSummary(String id, Instant expiresAt, String evidenceType, String scenario,
                                double finalPortfolio, double realFinalPortfolio, double maximumDrawdownPercent,
                                double nominalP10, double nominalP90, String notice) {
}