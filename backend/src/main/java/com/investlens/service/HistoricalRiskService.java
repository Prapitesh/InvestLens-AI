package com.investlens.service;

import com.investlens.dto.HistoricalRiskRequest;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;

@Service
public class HistoricalRiskService {

    public Map<String, Object> analyze(HistoricalRiskRequest request) {
        URI uri = URI.create(request.sourceUrl());
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || request.startDate().isAfter(request.endDate()) || request.endDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Provide an HTTPS source and valid historical date range");
        }
        double[] returns = request.dailyReturnsPercent().stream().mapToDouble(Double::doubleValue).toArray();
        double index = 1;
        double peak = 1;
        double drawdown = 0;
        for (double daily : returns) {
            if (!Double.isFinite(daily) || daily <= -100 || daily > 100) {
                throw new IllegalArgumentException("Daily returns must be finite and between -100 and 100 percent");
            }
            index *= 1 + daily / 100;
            if (!Double.isFinite(index)) {
                throw new IllegalArgumentException("Return series exceeds supported numerical range");
            }
            peak = Math.max(peak, index);
            drawdown = Math.max(drawdown, 100 * (1 - index / peak));
        }
        Arrays.sort(returns);
        int tail = Math.max(1, (int) Math.ceil(returns.length * 0.05));
        double var = -returns[tail - 1];
        double cvar = -Arrays.stream(returns, 0, tail).average().orElseThrow();
        return Map.of("evidenceType", "USER_SUPPLIED_HISTORICAL_UNVERIFIED",
                "source", request.source(), "sourceUrl", request.sourceUrl(),
                "startDate", request.startDate(), "endDate", request.endDate(),
                "observations", returns.length, "dailyVar95Percent", var,
                "dailyCvar95Percent", cvar, "maximumDrawdownPercent", drawdown,
                "assumption", "Empirical lower 5% tail of supplied ordered daily returns. Source authenticity not verified; no forecast.");
    }
}