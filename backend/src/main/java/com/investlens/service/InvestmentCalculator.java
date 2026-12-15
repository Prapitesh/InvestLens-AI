package com.investlens.service;

import com.investlens.dto.Projection;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@Service
public class InvestmentCalculator {
    private static final MathContext MC = MathContext.DECIMAL128;

    // Effective annual scenario return; contributions are made at month-end.
    public Projection monthly(BigDecimal contribution, int months, BigDecimal annualPercent) {
        validate(contribution, months, annualPercent);
        BigDecimal monthlyFactor = BigDecimal.valueOf(Math.pow(
                1.0 + annualPercent.doubleValue() / 100.0, 1.0 / 12.0));
        BigDecimal value = BigDecimal.ZERO;
        for (int i = 0; i < months; i++) {
            value = value.multiply(monthlyFactor, MC).add(contribution, MC);
        }
        return result(contribution.multiply(BigDecimal.valueOf(months)), value);
    }

    // Simplified annually compounded lump-sum scenario; not a bank quote.
    public Projection lumpSum(BigDecimal principal, int months, BigDecimal annualPercent) {
        validate(principal, months, annualPercent);
        BigDecimal factor = BigDecimal.valueOf(Math.pow(
                1.0 + annualPercent.doubleValue() / 100.0, months / 12.0));
        return result(principal, principal.multiply(factor, MC));
    }

    private void validate(BigDecimal amount, int months, BigDecimal rate) {
        if (amount == null || amount.signum() < 0 || months < 1 || months > 360
                || rate == null || rate.compareTo(BigDecimal.valueOf(-100)) <= 0
                || rate.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Invalid amount, duration or annual scenario return");
        }
    }

    private Projection result(BigDecimal invested, BigDecimal value) {
        invested = invested.setScale(2, RoundingMode.HALF_UP);
        value = value.setScale(2, RoundingMode.HALF_UP);
        return new Projection(invested, value, value.subtract(invested));
    }
}
