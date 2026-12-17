package com.investlens.service;

import com.investlens.dto.ResilienceRequest;
import com.investlens.dto.ResilienceResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;

@Service
public class ResilienceService {
    private static final int BASIS_POINTS = 10_000;
    private static final int MAX_MONTHS = 24;
    private static final List<Integer> DURATIONS = List.of(1, 3, 6, 9, 12, 18, 24);
    private static final List<Integer> LOSSES = List.of(0, 25, 50, 75, 100);

    public ResilienceResult analyze(ResilienceRequest request) {
        var profile = request.profile();
        long salary = cents(profile.salary());
        long living = scale(cents(profile.expenses()), BASIS_POINTS + bps(request.costIncreasePercent()));
        long emi = cents(profile.emi());
        long cash = cents(profile.emergencySavings());
        long emergency = cents(request.emergencyExpense());
        long income = scale(salary, BASIS_POINTS - bps(request.incomeLossPercent()));
        int months = request.durationMonths();
        long obligations = living + emi;
        var outcome = simulate(cash, income, obligations, emergency, months);

        int coveredMonths = 0;
        for (int month = 1; month <= MAX_MONTHS; month++) {
            if (requiredCash(income, obligations, emergency, month) > cash) {
                break;
            }
            coveredMonths = month;
        }
        LongPredicate safeIncomeLoss = loss -> requiredCash(
                scale(salary, BASIS_POINTS - loss), obligations, emergency, months) <= cash;
        Long maxIncomeLoss = maximumSafe(BASIS_POINTS, safeIncomeLoss);
        LongPredicate safeCut = cut -> requiredCash(income, obligations - cut, emergency, months) <= cash;
        Long cut = minimumSafe(living, safeCut);

        long starting = cents(request.startingPortfolio());
        long floor = cents(request.portfolioFloor());
        long stressed = scale(starting, BASIS_POINTS - bps(request.marketLossPercent()));
        Long maxMarketLoss = maximumSafe(BASIS_POINTS,
                loss -> scale(starting, BASIS_POINTS - loss) >= floor);

        return new ResilienceResult(outcome.unfunded == 0, stressed >= floor,
                money(outcome.cash), money(outcome.unfunded), outcome.firstUnfundedMonth,
                coveredMonths, percent(maxIncomeLoss), money(outcome.unfunded),
                cut == null ? null : money(cut), money(stressed), money(Math.max(0, floor - stressed)),
                percent(maxMarketLoss), List.copyOf(outcome.timeline), DURATIONS,
                heatmap(salary, obligations, cash, emergency),
                "Deterministic household cash-flow stress over 1-24 months. "
                        + "Income loss and living-cost increase persist throughout the crisis; emergency cost occurs in month one. "
                        + "EMI stays fixed. Investments and optional reserve contributions pause; monthly surplus is not saved. "
                        + "Portfolio shock is separate from liquid savings; no forced asset sales, borrowing or recovery assumed. "
                        + "Cut and cash actions are alternatives. Percent boundaries are searched in 0.01 percentage-point increments.");
    }

    private List<ResilienceResult.HeatmapRow> heatmap(long salary, long obligations, long cash, long emergency) {
        return LOSSES.stream().map(loss -> {
            long income = scale(salary, BASIS_POINTS - loss * 100L);
            var cells = DURATIONS.stream().map(months -> {
                long need = requiredCash(income, obligations, emergency, months);
                long remaining = Math.max(0, cash - need);
                long unfunded = Math.max(0, need - cash);
                String status = unfunded > 0 ? "SHORTFALL" : remaining == 0 ? "DEPLETED" : "COVERED";
                return new ResilienceResult.Cell(months, money(remaining), money(unfunded), status);
            }).toList();
            return new ResilienceResult.HeatmapRow(loss, cells);
        }).toList();
    }

    private Outcome simulate(long cash, long income, long obligations, long emergency, int months) {
        List<ResilienceResult.Month> timeline = new ArrayList<>();
        long unfunded = 0;
        Integer first = null;
        for (int month = 1; month <= months; month++) {
            long due = obligations + (month == 1 ? emergency : 0);
            long deficit = Math.max(0, due - income);
            long paid = Math.min(cash, deficit);
            cash -= paid;
            long unpaid = deficit - paid;
            unfunded += unpaid;
            if (unpaid > 0 && first == null) {
                first = month;
            }
            timeline.add(new ResilienceResult.Month(month, money(income), money(due), money(cash), money(unpaid)));
        }
        return new Outcome(cash, unfunded, first, timeline);
    }

    private long requiredCash(long income, long obligations, long emergency, int months) {
        return Math.max(0, obligations + emergency - income)
                + (months - 1L) * Math.max(0, obligations - income);
    }

    private Long maximumSafe(long high, LongPredicate safe) {
        if (!safe.test(0)) {
            return null;
        }
        long low = 0;
        while (low < high) {
            long mid = low + (high - low + 1) / 2;
            if (safe.test(mid)) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    private Long minimumSafe(long high, LongPredicate safe) {
        if (!safe.test(high)) {
            return null;
        }
        long low = 0;
        while (low < high) {
            long mid = low + (high - low) / 2;
            if (safe.test(mid)) {
                high = mid;
            } else {
                low = mid + 1;
            }
        }
        return low;
    }

    private long cents(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }

    private long bps(BigDecimal percentage) {
        return percentage.movePointRight(2).longValueExact();
    }

    private long scale(long amount, long factor) {
        return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(factor))
                .divide(BigDecimal.valueOf(BASIS_POINTS), 0, RoundingMode.HALF_UP).longValueExact();
    }

    private BigDecimal money(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }

    private BigDecimal percent(Long basisPoints) {
        return basisPoints == null ? null : BigDecimal.valueOf(basisPoints, 2);
    }

    private record Outcome(long cash, long unfunded, Integer firstUnfundedMonth,
                           List<ResilienceResult.Month> timeline) {
    }
}
