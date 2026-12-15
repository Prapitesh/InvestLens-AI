package com.investlens.service;

import com.investlens.dto.KnowledgeSource;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class KnowledgeService {

    private record Entry(KnowledgeSource source, List<String> keywords) {
        long relevance(String question) {
            return keywords.stream().filter(question::contains).count();
        }
    }

    // Short original summaries of public investor-education references, not live financial data.
    private final List<Entry> entries = List.of(
            new Entry(new KnowledgeSource("SEBI Investor - Factors to consider",
                    "https://investor.sebi.gov.in/investment-thingsbeforeinv.html",
                    "Financial goals, investment horizon and the ability to tolerate losses are important when evaluating investments."),
                    List.of("salary", "goal", "budget", "afford", "duration", "risk", "savings")),
            new Entry(new KnowledgeSource("SEBI Investor - Understanding mutual funds",
                    "https://investor.sebi.gov.in/understanding_mf.html",
                    "A SIP is a contribution method, not an asset class. Mutual fund units have market-linked values, and a SIP does not remove the risk of loss."),
                    List.of("sip", "mutual", "fund", "equity", "market", "return")),
            new Entry(new KnowledgeSource("SEBI Investor - Riskometer",
                    "https://investor.sebi.gov.in/riskometer.html",
                    "A scheme's Riskometer communicates its assessed risk category. Check the actual scheme disclosure before investing."),
                    List.of("risk", "equity", "loss", "safe", "mutual", "fund")),
            new Entry(new KnowledgeSource("DICGC - Deposit insurance FAQ",
                    "https://www.dicgc.org.in/FAQs",
                    "Eligible bank deposits have insurance limits and aggregation rules. A bank recurring deposit earns contractual interest rather than fluctuating with mutual fund NAV. Bank credit, inflation and early withdrawal risks remain. Check actual coverage and terms."),
                    List.of("fd", "rd", "deposit", "bank", "insurance", "fixed", "recurring")),
            new Entry(new KnowledgeSource("SEBI Investor - Due diligence",
                    "https://investor.sebi.gov.in/due_diligence.html",
                    "Review the investment's disclosed terms and risks before making a decision; an attractive return is not enough."),
                    List.of("withdraw", "penalty", "charge", "fee", "exit", "compare", "platform"))
    );

    public List<KnowledgeSource> retrieve(String question) {
        String normalized = question.toLowerCase(Locale.ROOT);
        List<KnowledgeSource> matches = entries.stream()
                .filter(entry -> entry.relevance(normalized) > 0)
                .sorted(Comparator.comparingLong((Entry entry) -> entry.relevance(normalized)).reversed())
                .limit(3).map(Entry::source).toList();
        return matches.isEmpty() ? List.of(entries.getFirst().source()) : matches;
    }
}