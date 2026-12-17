package com.investlens.service;

import com.investlens.dto.FinancialProfile;
import com.investlens.dto.PortfolioResult;
import com.investlens.dto.RiskScenarioRequest;
import com.investlens.model.RiskLevel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RiskScenarioCashTest {
    private static BigDecimal bd(long value) {
        return BigDecimal.valueOf(value);
    }

    @Test
    void proposedAllocationIncludesUnallocatedCashInsteadOfRenormalizing() {
        ProductCatalog catalog = mock(ProductCatalog.class);
        PortfolioService allocator = mock(PortfolioService.class);
        when(catalog.list()).thenReturn(ProductCatalog.demoProducts());
        FinancialProfile profile = new FinancialProfile(bd(20000), bd(19000), bd(0), bd(0),
                bd(10000), bd(1000), 12, RiskLevel.LOW, true);
        when(allocator.allocate(profile)).thenReturn(new PortfolioResult(bd(500), bd(500),
                List.of(new PortfolioResult.Allocation("rd", "RD", bd(500), bd(50))),
                null, null, null, "Test", "Test"));
        RiskScenarioService service = new RiskScenarioService(catalog, allocator);
        RiskScenarioRequest request = new RiskScenarioRequest(profile, RiskScenarioRequest.Scenario.BASELINE,
                bd(100000), bd(0), 1, bd(0), Map.of());
        var result = service.simulate(request);
        assertEquals(0, bd(50).compareTo(service.weights(request).get("rd")));
        assertEquals(0, bd(50).compareTo((BigDecimal) result.assumptions().get("unallocatedCashWeightPercent")));
        assertEquals(3.0, ((Number) result.assumptions().get("annualReturnPercent")).doubleValue(), 0.001);
        assertEquals(100000 * Math.pow(1.03, 1.0 / 12) + 1000,
                result.timeline().getFirst().portfolio(), 0.01);
    }

    @Test
    void noEligibleAllocationRemainsZeroReturnCash() {
        ProductCatalog catalog = mock(ProductCatalog.class);
        PortfolioService allocator = mock(PortfolioService.class);
        when(catalog.list()).thenReturn(ProductCatalog.demoProducts());
        FinancialProfile profile = new FinancialProfile(bd(20000), bd(19900), bd(0), bd(0),
                bd(10000), bd(100), 12, RiskLevel.LOW, true);
        when(allocator.allocate(profile)).thenReturn(new PortfolioResult(bd(0), bd(100),
                List.of(), null, null, null, "Test", "Test"));
        var result = new RiskScenarioService(catalog, allocator).simulate(
                new RiskScenarioRequest(profile, RiskScenarioRequest.Scenario.BASELINE,
                        bd(10000), bd(0), 1, bd(0), Map.of()));
        assertEquals(11200.0, result.finalPortfolio(), 0.01);
        assertEquals(11200.0, result.nominalP10(), 0.01);
        assertEquals(bd(100), result.assumptions().get("unallocatedCashWeightPercent"));
    }
}
