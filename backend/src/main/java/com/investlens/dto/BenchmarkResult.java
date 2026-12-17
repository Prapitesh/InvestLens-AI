package com.investlens.dto;

import java.util.List;
import java.util.Map;

public record BenchmarkResult(
        String evidenceType,
        double monthlyBudget,
        List<Comparison> comparisons,
        List<Change> proposedContributionChanges,
        List<Sensitivity> sensitivity,
        Map<String, Object> assumptions,
        List<String> reasons,
        List<String> invalidators
) {
    public record Comparison(String strategy, boolean available, Map<String, Double> monthlyAllocation,
                             double unallocatedMonthly, double baseValue, double adverseValue,
                             double favorableValue, double realBaseValue, List<String> warnings) {
    }

    public record Change(String productId, double currentMonthly, double proposedMonthly,
                         double monthlyChange, double projectedBaseImpact, String reason) {
    }

    public record Sensitivity(String assumption, double value, double monthlyBudget,
                              double nominalFinalValue, double realFinalValue) {
    }
}