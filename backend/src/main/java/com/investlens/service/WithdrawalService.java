package com.investlens.service;

import com.investlens.dto.Projection;
import com.investlens.dto.WithdrawalRequest;
import com.investlens.dto.WithdrawalResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class WithdrawalService {

    private final InvestmentCalculator calculator;

    public WithdrawalService(InvestmentCalculator calculator) {
        this.calculator = calculator;
    }

    public WithdrawalResult simulate(WithdrawalRequest request) {
        if (request.withdrawalMonth() > request.plannedMonths()) {
            throw new IllegalArgumentException("Withdrawal month must not exceed planned duration");
        }
        Projection planned = project(request, request.plannedMonths());
        Projection early = project(request, request.withdrawalMonth());
        BigDecimal penalty = request.withdrawalMonth() == request.plannedMonths() ? BigDecimal.ZERO
                : early.finalValue().multiply(request.withdrawalPenaltyPercent().movePointLeft(2));
        penalty = penalty.setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = early.finalValue().subtract(penalty);
        return new WithdrawalResult(planned, early, penalty, net, net.subtract(early.invested()),
                "Hypothetical charge on accumulated value; actual FD penalties, fund exit loads and taxes vary.");
    }

    private Projection project(WithdrawalRequest request, int months) {
        return request.lumpSum()
                ? calculator.lumpSum(request.amount(), months, request.annualRate())
                : calculator.monthly(request.amount(), months, request.annualRate());
    }
}