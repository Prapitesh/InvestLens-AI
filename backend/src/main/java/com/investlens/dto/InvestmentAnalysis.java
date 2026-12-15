package com.investlens.dto;

import com.investlens.model.InvestmentProduct;
import java.util.List;

public record InvestmentAnalysis(BudgetResult budget, List<Option> eligible,
                                 List<Excluded> excluded, String disclaimer) {
    public record Option(InvestmentProduct product, int suitabilityScore,
                         Projection adverse, Projection base, Projection favorable,
                         List<String> reasons) {}
    public record Excluded(String productId, List<String> reasons) {}
}
