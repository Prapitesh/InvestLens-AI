package com.investlens.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record ShareRequest(@NotNull @Valid RiskScenarioRequest scenario, @AssertTrue boolean consent) {
}