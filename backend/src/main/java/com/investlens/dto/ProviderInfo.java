package com.investlens.dto;

import java.time.LocalDate;
import java.util.List;

public record ProviderInfo(
        String id,
        String name,
        String category,
        List<String> modeledProductIds,
        String features,
        String officialUrl,
        LocalDate sourceCheckedOn,
        String caveat
) {
    public ProviderInfo {
        modeledProductIds = List.copyOf(modeledProductIds);
    }
}