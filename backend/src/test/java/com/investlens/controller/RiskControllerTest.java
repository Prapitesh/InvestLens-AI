package com.investlens.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:investlens-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureMockMvc
@WithMockUser
class RiskControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String REQUEST = """
            {"profile":{"salary":50000,"expenses":25000,"emi":5000,"monthlyReserve":5000,
            "emergencySavings":90000,"desiredMonthlyInvestment":5000,"months":60,
            "riskTolerance":"HIGH","needsEarlyWithdrawal":true},"scenario":"MARKET_CRASH",
            "startingPortfolio":100000,"emergencyExpense":40000,"disruptionMonths":3,
            "annualInflation":6,"currentWeights":{"equity":100}}
            """;

    @Test
    void crashHasDrawdownAndConfidenceRange() throws Exception {
        mvc.perform(post("/api/risk/scenario").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isOk()).andExpect(jsonPath("$.evidenceType").value("SIMULATED"))
                .andExpect(jsonPath("$.maximumDrawdownPercent", greaterThan(30.0)))
                .andExpect(jsonPath("$.timeline[0].portfolio", lessThan(100000.0)))
                .andExpect(jsonPath("$.nominalP90", greaterThan(100000.0)));
    }

    @Test
    void jobLossConsumesCashAndSuspendsContributions() throws Exception {
        mvc.perform(post("/api/risk/scenario").contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST.replace("MARKET_CRASH", "JOB_LOSS")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.timeline[0].salary").value(0))
                .andExpect(jsonPath("$.timeline[0].contribution").value(0))
                .andExpect(jsonPath("$.remainingEmergencySavings").value(0))
                .andExpect(jsonPath("$.timeline[3].contribution").value(5000));
    }

    @Test
    void invalidWeightsRejected() throws Exception {
        mvc.perform(post("/api/risk/scenario").contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST.replace("\"equity\":100", "\"equity\":90")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historicalMetricsUseProvidedSeries() throws Exception {
        mvc.perform(post("/api/risk/historical").contentType(MediaType.APPLICATION_JSON).content("""
                {"source":"Synthetic unit test only","sourceUrl":"https://example.com",
                 "startDate":"2024-01-01","endDate":"2024-02-01",
                 "dailyReturnsPercent":[-10,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]}
                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.dailyVar95Percent").value(10))
                .andExpect(jsonPath("$.dailyCvar95Percent").value(10))
                .andExpect(jsonPath("$.evidenceType").value("USER_SUPPLIED_HISTORICAL_UNVERIFIED"));
    }
}