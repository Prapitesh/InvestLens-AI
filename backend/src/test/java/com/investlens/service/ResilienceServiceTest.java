package com.investlens.service;

import com.investlens.dto.FinancialProfile;
import com.investlens.dto.ResilienceRequest;
import com.investlens.model.RiskLevel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResilienceServiceTest {
    private final ResilienceService service = new ResilienceService();

    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private FinancialProfile profile(String income, String living, String emi, String cash) {
        return new FinancialProfile(bd(income), bd(living), bd(emi), bd("0"),
                bd(cash), bd("0"), 60, RiskLevel.HIGH, true);
    }

    private ResilienceRequest request(FinancialProfile profile, int months, String loss,
                                      String increase, String emergency, String floor) {
        return new ResilienceRequest(profile, months, bd(loss), bd(increase),
                bd(emergency), bd("100000"), bd("30"), bd(floor));
    }

    @Test
    void knownCompoundCrisisAndReverseBoundary() {
        var result = service.analyze(request(profile("50000", "25000", "5000", "90000"),
                6, "100", "10", "20000", "70000"));
        assertFalse(result.liquidityCovered());
        assertTrue(result.portfolioFloorMet());
        assertEquals(bd("125000.00"), result.unfundedExpenses());
        assertEquals(bd("125000.00"), result.additionalCashNeeded());
        assertEquals(3, result.firstUnfundedMonth());
        assertEquals(2, result.maximumCoveredMonths());
        assertEquals(bd("58.33"), result.maximumIncomeLossPercent());
        assertEquals(bd("20833.34"), result.minimumMonthlyExpenseCut());
        assertEquals(bd("30.00"), result.maximumMarketLossPercent());
        assertEquals(bd("70000.00"), result.stressedPortfolio());
        assertEquals(5, result.heatmap().size());
        assertEquals(7, result.heatmap().get(4).cells().size());
        assertEquals(result.unfundedExpenses(), result.heatmap().get(4).cells().get(2).unfundedExpenses());
        assertEquals(6, result.timeline().size());
    }

    @Test
    void exactDepletionIsCoveredWithoutShortfall() {
        var result = service.analyze(request(profile("0", "100", "0", "300"),
                3, "100", "0", "0", "70000"));
        assertTrue(result.liquidityCovered());
        assertEquals(bd("0.00"), result.remainingCash());
        assertNull(result.firstUnfundedMonth());
        assertEquals(3, result.maximumCoveredMonths());
        assertEquals(bd("0.00"), result.minimumMonthlyExpenseCut());
        assertEquals("DEPLETED", result.heatmap().get(4).cells().get(1).status());
    }

    @Test
    void impossibleEvenWithZeroIncomeLossAndZeroLivingCosts() {
        var result = service.analyze(request(profile("0", "0", "500", "0"),
                1, "0", "0", "100", "110000"));
        assertNull(result.maximumIncomeLossPercent());
        assertNull(result.minimumMonthlyExpenseCut());
        assertNull(result.maximumMarketLossPercent());
        assertEquals(bd("40000.00"), result.portfolioFloorGap());
        assertEquals(0, result.maximumCoveredMonths());
        assertEquals(1, result.firstUnfundedMonth());
    }

    @Test
    void surplusOffsetsFirstMonthCostButDoesNotReplenishCash() {
        var result = service.analyze(request(profile("1000", "500", "0", "100"),
                3, "0", "0", "550", "70000"));
        assertTrue(result.liquidityCovered());
        assertEquals(bd("50.00"), result.remainingCash());
        assertEquals(24, result.maximumCoveredMonths());
    }

    @Test
    void reverseBoundaryIsCentAccurateAndMonotone() {
        var result = service.analyze(request(profile("50000", "25000", "5000", "90000"),
                6, "58.33", "10", "20000", "70000"));
        assertTrue(result.liquidityCovered());
        var next = service.analyze(request(profile("50000", "25000", "5000", "90000"),
                6, "58.34", "10", "20000", "70000"));
        assertFalse(next.liquidityCovered());
    }
}
