package com.investlens.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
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
class PortfolioControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String PROFILE = """
            {"profile":{"salary":50000,"expenses":25000,"emi":5000,
             "monthlyReserve":5000,"emergencySavings":90000,"desiredMonthlyInvestment":5000,
             "months":60,"riskTolerance":"LOW","needsEarlyWithdrawal":true}}
            """;

    @Test
    void lowRiskAllocationUsesOnlyEligibleProduct() throws Exception {
        mvc.perform(post("/api/portfolio/allocate").contentType(MediaType.APPLICATION_JSON).content(PROFILE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allocations", hasSize(1)))
                .andExpect(jsonPath("$.allocations[0].productId").value("rd"))
                .andExpect(jsonPath("$.monthlyInvestment").value(5000))
                .andExpect(jsonPath("$.unallocatedMonthly").value(0))
                .andExpect(jsonPath("$.base.finalValue").value(347428.93));
    }

    @Test
    void insufficientBudgetReturnsEmptyAllocation() throws Exception {
        mvc.perform(post("/api/portfolio/allocate").contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE.replace("50000", "20000")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allocations", hasSize(0)))
                .andExpect(jsonPath("$.monthlyInvestment").value(0));
    }

    @Test
    void highToleranceAllocationDoesNotExceedBudget() throws Exception {
        mvc.perform(post("/api/portfolio/allocate").contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE.replace("LOW", "HIGH")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyInvestment", lessThanOrEqualTo(5000.0)))
                .andExpect(jsonPath("$.disclaimer").isNotEmpty());
    }

    @Test
    void missingProfileRejected() throws Exception {
        mvc.perform(post("/api/portfolio/allocate").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}