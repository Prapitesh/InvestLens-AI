package com.investlens.service;

import com.investlens.dto.EvidenceAnswer;
import com.investlens.dto.FinancialProfile;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class EvidenceService {

    private static final LocalDate CHECKED_ON = LocalDate.of(2026, 12, 17);
    private final KnowledgeService knowledge;
    private final RecommendationService recommendations;

    public EvidenceService(KnowledgeService knowledge, RecommendationService recommendations) {
        this.knowledge = knowledge;
        this.recommendations = recommendations;
    }

    public EvidenceAnswer answer(FinancialProfile profile, String question) {
        // Only supported educational topics are accepted. No arbitrary query is sent to an LLM here.
        String query = question.strip().toLowerCase(Locale.ROOT);
        String retrievalQuery = switch (query) {
            case "risk", "why this result", "affordability" -> "risk salary budget investment goal";
            case "sip versus rd", "mutual fund vs recurring deposit" -> "mutual fund sip bank recurring deposit";
            case "withdrawal", "fees" -> "withdrawal fees charges";
            default -> null;
        };
        if (retrievalQuery == null) {
            return new EvidenceAnswer(false, "UNSUPPORTED", "This evidence library cannot answer that query. "
                    + "Use risk, affordability, SIP versus RD, withdrawal or fees.", List.of(),
                    List.of(), List.of(), "No unsupported financial claims are generated.");
        }
        var sources = knowledge.retrieve(retrievalQuery);
        List<EvidenceAnswer.Citation> citations = new ArrayList<>();
        StringBuilder answer = new StringBuilder();
        for (int index = 0; index < sources.size(); index++) {
            var source = sources.get(index);
            int id = index + 1;
            citations.add(new EvidenceAnswer.Citation(id, source.title(), source.url(), source.summary(), CHECKED_ON));
            answer.append(source.summary()).append(" [").append(id).append("] ");
        }
        var analysis = recommendations.analyze(profile);
        List<String> why = new ArrayList<>();
        why.add("Java-calculated affordable monthly contribution: INR "
                + analysis.budget().affordableInvestment().toPlainString());
        why.add("Eligible modeled products: " + analysis.eligible().size() + "; excluded: " + analysis.excluded().size());
        why.add("The recommendation uses budget, duration, risk preference and illustrative scenario rates.");
        return new EvidenceAnswer(true, "CURATED_EDUCATIONAL_SOURCES", answer.toString().strip(),
                citations, why, List.of("Actual scheme terms, returns, fees or risk ratings differ.",
                "Income, living costs and emergency reserves may change.",
                "Sources can change after the displayed check date."),
                "Extractive grounded answer with citations; calculations remain typed Java results. Not live market data.");
    }
}