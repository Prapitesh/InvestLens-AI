package com.investlens.service;

import com.investlens.dto.BudgetResult;
import com.investlens.dto.FinancialProfile;
import com.investlens.dto.StressRequest;
import com.investlens.dto.StressResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class StressService {

    private final BudgetService budgetService;

    public StressService(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    public StressResult simulate(StressRequest request) {
        FinancialProfile profile = request.profile();
        BigDecimal adjustedSalary = profile.salary()
                .multiply(BigDecimal.ONE.subtract(request.salaryReductionPercent().movePointLeft(2)))
                .setScale(2, RoundingMode.HALF_UP);
        FinancialProfile stressedProfile = new FinancialProfile(
                adjustedSalary, profile.expenses(), profile.emi(), profile.monthlyReserve(),
                profile.emergencySavings(), profile.desiredMonthlyInvestment(), profile.months(),
                profile.riskTolerance(), profile.needsEarlyWithdrawal());
        BudgetResult baseline = budgetService.analyze(profile);
        BudgetResult stressed = budgetService.analyze(stressedProfile, request.emergencyExpense());
        BigDecimal investmentReduction = baseline.affordableInvestment()
                .subtract(stressed.affordableInvestment()).max(BigDecimal.ZERO);

        return new StressResult(baseline, stressed, adjustedSalary, investmentReduction, request.emergencyExpense());
    }
}