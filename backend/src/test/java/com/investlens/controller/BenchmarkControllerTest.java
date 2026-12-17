package com.investlens.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:investlens-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=update"
})
@AutoConfigureMockMvc
@WithMockUser
class BenchmarkControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String REQUEST = """
            {"profile":{"salary":50000,"expenses":25000,"emi":5000,"monthlyReserve":5000,
            "emergencySavings":90000,"desiredMonthlyInvestment":5000,"months":60,
            "riskTolerance":"HIGH","needsEarlyWithdrawal":true},
            "annualInflation":6,"currentWeights":{"equity":100}}
            """;

    @Test
    void returnsFourBenchmarksAndSensitivity() throws Exception {
        mvc.perform(post("/api/portfolio/compare").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isOk()).andExpect(jsonPath("$.evidenceType").value("SIMULATED"))
                .andExpect(jsonPath("$.comparisons", hasSize(4)))
                .andExpect(jsonPath("$.comparisons[2].monthlyAllocation.equity").value(5000))
                .andExpect(jsonPath("$.sensitivity", hasSize(7)))
                .andExpect(jsonPath("$.assumptions.productRates", hasSize(4)));
    }

    @Test
    void missingCurrentWeightsIsExplicit() throws Exception {
        mvc.perform(post("/api/portfolio/compare").contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST.replace("{\"equity\":100}", "{}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.comparisons[2].available").value(false))
                .andExpect(jsonPath("$.proposedContributionChanges", hasSize(0)));
    }

    @Test
    void rejectsWeightsThatDoNotTotalOneHundred() throws Exception {
        mvc.perform(post("/api/portfolio/compare").contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST.replace("\"equity\":100", "\"equity\":50")))
                .andExpect(status().isBadRequest());
    }
}