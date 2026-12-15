package com.investlens.service;

import com.investlens.dto.BudgetResult;
import com.investlens.dto.FinancialProfile;
import com.investlens.dto.InvestmentAnalysis;
import com.investlens.dto.Projection;
import com.investlens.dto.StressRequest;
import com.investlens.model.RiskLevel;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinancialEngineTest {
    private final BudgetService budgets = new BudgetService();
    private final InvestmentCalculator calculator = new InvestmentCalculator();
    private final RecommendationService recommendations = new RecommendationService(budgets, testCatalog(), calculator);
    private static ProductCatalog testCatalog() {
        ProductCatalog catalog = org.mockito.Mockito.mock(ProductCatalog.class);
        org.mockito.Mockito.when(catalog.list()).thenReturn(ProductCatalog.demoProducts());
        return catalog;
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private FinancialProfile profile(String salary, int months, RiskLevel risk) {
        return new FinancialProfile(bd(salary), bd("25000"), bd("5000"), bd("5000"),
                bd("90000"), bd("5000"), months, risk, true);
    }

    @Test
    void budgetCapsInvestment() {
        BudgetResult result = budgets.analyze(profile("38000", 60, RiskLevel.LOW));
        assertEquals(bd("3000"), result.affordableInvestment());
        assertFalse(result.reserveWarning());
    }
    @Test
    void deficitDoesNotRecommendInvestments() {
        InvestmentAnalysis result = recommendations.analyze(profile("30000", 60, RiskLevel.HIGH));
        assertTrue(result.eligible().isEmpty());
        assertEquals(bd("5000"), result.budget().monthlyShortfall());
    }
    @Test
    void zeroReturnMatchesContributions() {
        Projection p = calculator.monthly(bd("5000"), 60, bd("0"));
        assertEquals(bd("300000.00"), p.finalValue());
        assertEquals(bd("0.00"), p.profitOrLoss());
    }
    @Test
    void negativeReturnProducesLoss() {
        assertTrue(calculator.monthly(bd("5000"), 60, bd("-5")).profitOrLoss().signum() < 0);
    }
    @Test
    void lumpSumCompoundsAnnually() {
        assertEquals(bd("12100.00"), calculator.lumpSum(bd("10000"), 24, bd("10")).finalValue());
    }
    @Test
    void lowRiskExcludesEquity() {
        var result = recommendations.analyze(profile("50000", 60, RiskLevel.LOW));
        assertEquals(1, result.eligible().size());
        assertEquals("rd", result.eligible().getFirst().product().id());
        assertEquals(3, result.excluded().size());
    }
    @Test
    void shortHorizonExcludesEquity() {
        assertTrue(recommendations.analyze(profile("50000", 12, RiskLevel.HIGH))
                .excluded().stream().anyMatch(e -> e.productId().equals("equity")));
    }
    @Test
    void salaryReductionAndEmergencyDecreaseCapacity() {
        var result = new StressService(budgets).simulate(new StressRequest(profile("40000",60,RiskLevel.MEDIUM),
                bd("20"), bd("1000")));
        assertEquals(bd("32000.00"), result.adjustedSalary());
        assertEquals(0, result.stressed().affordableInvestment().signum());
        assertEquals(bd("5000"), result.investmentReduction());
    }
    @Test
    void invalidDurationRejected() {
        assertThrows(IllegalArgumentException.class, () -> calculator.monthly(bd("5000"), 0, bd("5")));
    }
}
