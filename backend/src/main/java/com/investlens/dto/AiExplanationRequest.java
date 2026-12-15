package com.investlens.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AiExplanationRequest(
        @NotNull @Valid FinancialProfile profile,
        @NotBlank @Size(max = 400) String question
) {
}