package com.investlens.dto;

import java.time.LocalDate;
import java.util.List;

public record EvidenceAnswer(boolean supported, String evidenceType, String answer,
                             List<Citation> citations, List<String> whyThisResult,
                             List<String> whatCouldInvalidate, String notice) {
    public record Citation(int id, String title, String url, String summary, LocalDate sourceCheckedOn) {
    }
}