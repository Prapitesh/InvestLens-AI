package com.investlens.service;

import com.investlens.dto.Projection;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@Service
public class InvestmentCalculator {

    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL128;
    private static final int MONTHS_PER_YEAR = 12;
    private static final int MAX_MONTHS = 360;
    private static final BigDecimal MIN_ANNUAL_RATE = BigDecimal.valueOf(-100);
    private static final BigDecimal MAX_ANNUAL_RATE = BigDecimal.valueOf(100);
    private static final BigDecimal MAX_AMOUNT = BigDecimal.valueOf(100_000_000);

    // Effective annual scenario return; contributions are made at month-end.
    public Projection monthly(BigDecimal contribution, int months, BigDecimal annualPercent) {
        validate(contribution, months, annualPercent);
        BigDecimal monthlyFactor = growthFactor(annualPercent, 1.0 / MONTHS_PER_YEAR);
        BigDecimal value = BigDecimal.ZERO;
        for (int month = 0; month < months; month++) {
            value = value.multiply(monthlyFactor, MATH_CONTEXT).add(contribution, MATH_CONTEXT);
        }
        return result(contribution.multiply(BigDecimal.valueOf(months)), value);
    }

    // Simplified effective-annual-rate lump-sum scenario, not a bank quote.
    public Projection lumpSum(BigDecimal principal, int months, BigDecimal annualPercent) {
        validate(principal, months, annualPercent);
        BigDecimal factor = growthFactor(annualPercent, (double) months / MONTHS_PER_YEAR);
        return result(principal, principal.multiply(factor, MATH_CONTEXT));
    }

    private BigDecimal growthFactor(BigDecimal annualPercent, double years) {
        BigDecimal annualFactor = BigDecimal.ONE.add(annualPercent.movePointLeft(2));
        return BigDecimal.valueOf(Math.pow(annualFactor.doubleValue(), years));
    }

    private void validate(BigDecimal amount, int months, BigDecimal annualRate) {
        if (amount == null || amount.signum() < 0 || amount.compareTo(MAX_AMOUNT) > 0
                || months < 1 || months > MAX_MONTHS || annualRate == null
                || annualRate.compareTo(MIN_ANNUAL_RATE) <= 0
                || annualRate.compareTo(MAX_ANNUAL_RATE) > 0) {
            throw new IllegalArgumentException("Invalid amount, duration or annual scenario return");
        }
    }

    private Projection result(BigDecimal invested, BigDecimal value) {
        BigDecimal roundedInvested = invested.setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundedValue = value.setScale(2, RoundingMode.HALF_UP);
        return new Projection(roundedInvested, roundedValue, roundedValue.subtract(roundedInvested));
    }
}