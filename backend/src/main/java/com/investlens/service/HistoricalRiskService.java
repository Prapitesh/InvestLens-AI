package com.investlens.service;

import com.investlens.dto.HistoricalRiskRequest;
import com.investlens.dto.HistoricalRiskResult;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;

@Service
public class HistoricalRiskService {

    private static final int WINDOW = 20;

    public HistoricalRiskResult analyze(HistoricalRiskRequest request) {
        URI uri = URI.create(request.sourceUrl());
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || request.startDate().isAfter(request.endDate()) || request.endDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Provide an HTTPS source and valid historical date range");
        }
        double[] returns = request.dailyReturnsPercent().stream().mapToDouble(Double::doubleValue).toArray();
        if (returns.length > ChronoUnit.DAYS.between(request.startDate(), request.endDate()) + 1) {
            throw new IllegalArgumentException("More observations than calendar days in the stated date range");
        }
        double logIndex = 0;
        double logPeak = 0;
        double drawdown = 0;
        for (double daily : returns) {
            if (!Double.isFinite(daily) || daily <= -100 || daily > 100) {
                throw new IllegalArgumentException("Daily returns must be finite and greater than -100 through 100 percent");
            }
            logIndex += Math.log1p(daily / 100);
            logPeak = Math.max(logPeak, logIndex);
            drawdown = Math.max(drawdown, -100 * Math.expm1(logIndex - logPeak));
        }
        if (logIndex > 690) {
            throw new IllegalArgumentException("Return series exceeds supported numerical range");
        }
        int backtestDays = Math.max(0, returns.length - WINDOW);
        int exceedances = 0;
        // No look-ahead: estimate the loss threshold from the preceding 20 observations.
        for (int index = WINDOW; index < returns.length; index++) {
            double[] previous = Arrays.copyOfRange(returns, index - WINDOW, index);
            Arrays.sort(previous);
            if (returns[index] < previous[0]) {
                exceedances++;
            }
        }
        Arrays.sort(returns);
        int tail = Math.max(1, (int) Math.ceil(returns.length * 0.05));
        double var = -returns[tail - 1];
        double cvar = -Arrays.stream(returns, 0, tail).average().orElseThrow();
        return new HistoricalRiskResult("USER_SUPPLIED_HISTORICAL_UNVERIFIED", request.source(), request.sourceUrl(),
                request.startDate(), request.endDate(), returns.length, var, cvar, drawdown,
                100 * Math.expm1(logIndex), WINDOW, backtestDays, exceedances,
                backtestDays == 0 ? null : 100.0 * exceedances / backtestDays,
                "Empirical signed loss at the lower 5% tail of supplied ordered daily returns. "
                        + "Rolling 20-observation VaR exceedance check uses only prior returns. "
                        + "This checks risk-threshold coverage, not allocation strategy performance; "
                        + "source authenticity is not verified and no future forecast is made.");
    }
}