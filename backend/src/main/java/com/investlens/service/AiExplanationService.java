package com.investlens.service;

import com.investlens.dto.AiExplanationRequest;
import com.investlens.dto.AiExplanationResult;
import com.investlens.dto.InvestmentAnalysis;
import com.investlens.dto.KnowledgeSource;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AiExplanationService {

    private static final String NOTICE = "Deterministic explanation using Java calculations and curated reference notes. "
            + "Rates are illustrative, not verified offers.";
    private final RecommendationService recommendationService;
    private final KnowledgeService knowledgeService;

    public AiExplanationService(RecommendationService recommendationService, KnowledgeService knowledgeService) {
        this.recommendationService = recommendationService;
        this.knowledgeService = knowledgeService;
    }

    public AiExplanationResult explain(AiExplanationRequest request) {
        InvestmentAnalysis analysis = recommendationService.analyze(request.profile());
        List<KnowledgeSource> sources = knowledgeService.retrieve(request.question());
        String summary = summarize(analysis);
        String notes = String.join("\n", sources.stream()
                .map(source -> source.title() + ": " + source.summary()).toList());
        String answer = summary + "\n" + notes;
        return new AiExplanationResult(false, answer, answer, sources, analysis, NOTICE);
    }

    private String summarize(InvestmentAnalysis analysis) {
        StringBuilder summary = new StringBuilder("Monthly surplus: INR ")
                .append(analysis.budget().surplus().toPlainString())
                .append(". Modeled affordable contribution: INR ")
                .append(analysis.budget().affordableInvestment().toPlainString())
                .append(". ");
        if (analysis.budget().reserveWarning()) {
            summary.append("Emergency savings are below the prototype's three-month threshold. ");
        }
        if (analysis.eligible().isEmpty()) {
            summary.append("No catalog product meets the current constraints. ");
        } else {
            for (InvestmentAnalysis.Option option : analysis.eligible()) {
                summary.append(option.product().name()).append(": score ")
                        .append(option.suitabilityScore()).append("/100; base maturity INR ")
                        .append(option.base().finalValue().toPlainString())
                        .append("; adverse profit/loss INR ")
                        .append(option.adverse().profitOrLoss().toPlainString()).append(". ");
            }
        }
        return summary.append(analysis.disclaimer()).toString();
    }
}
