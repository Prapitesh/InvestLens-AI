package com.investlens.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PortfolioRequest(@NotNull @Valid FinancialProfile profile) {
}