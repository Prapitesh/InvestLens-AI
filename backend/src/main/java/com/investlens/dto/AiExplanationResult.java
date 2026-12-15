package com.investlens.dto;

import java.util.List;

public record AiExplanationResult(
        boolean generatedByAi,
        String answer,
        String groundedSummary,
        List<KnowledgeSource> sources,
        InvestmentAnalysis analysis,
        String notice
) {
    public AiExplanationResult {
        sources = List.copyOf(sources);
    }
}