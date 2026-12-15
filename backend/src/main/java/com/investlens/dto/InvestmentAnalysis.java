package com.investlens.dto;

import com.investlens.model.InvestmentProduct;

import java.util.List;

public record InvestmentAnalysis(
        BudgetResult budget,
        List<Option> eligible,
        List<Excluded> excluded,
        String disclaimer
) {
    public InvestmentAnalysis {
        eligible = List.copyOf(eligible);
        excluded = List.copyOf(excluded);
    }

    public record Option(
            InvestmentProduct product,
            int suitabilityScore,
            Projection adverse,
            Projection base,
            Projection favorable,
            List<String> reasons
    ) {
        public Option {
            reasons = List.copyOf(reasons);
        }
    }

    public record Excluded(String productId, List<String> reasons) {
        public Excluded {
            reasons = List.copyOf(reasons);
        }
    }
}