package com.investlens.service;

import com.investlens.dto.KnowledgeSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class KnowledgeServiceTest {

    private final KnowledgeService knowledge = new KnowledgeService();

    @Test
    void comparesDepositsAndFundsUsingBothSources() {
        List<KnowledgeSource> sources = knowledge.retrieve(
                "How does a mutual fund SIP differ from a bank recurring deposit?");
        assertTrue(sources.stream().anyMatch(source -> source.title().contains("Deposit insurance")));
        assertTrue(sources.stream().anyMatch(source -> source.title().contains("Understanding mutual funds")));
    }

    @Test
    void unrelatedWordDoesNotMatchShortDepositAbbreviation() {
        List<KnowledgeSource> sources = knowledge.retrieve("How can I afford my goal?");
        assertTrue(sources.stream().noneMatch(source -> source.title().contains("Deposit insurance")));
    }

    @Test
    void noKeywordStillReturnsGeneralEducationalReference() {
        assertTrue(knowledge.retrieve("hello").getFirst().title().contains("Factors to consider"));
    }
}