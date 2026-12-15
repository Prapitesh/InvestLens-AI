package com.investlens.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.lessThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class InvestmentControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private ObjectNode profile() {
        return mapper.createObjectNode()
                .put("salary", 50000).put("expenses", 25000).put("emi", 5000)
                .put("monthlyReserve", 5000).put("emergencySavings", 90000)
                .put("desiredMonthlyInvestment", 5000).put("months", 60)
                .put("riskTolerance", "LOW").put("needsEarlyWithdrawal", true);
    }

    private ObjectNode calculation() {
        return mapper.createObjectNode().put("amount", 5000).put("months", 60)
                .put("annualRate", 0).put("lumpSum", false);
    }

    private ObjectNode stress() {
        ObjectNode request = mapper.createObjectNode();
        request.set("profile", profile());
        return request.put("salaryReductionPercent", 40).put("emergencyExpense", 1000);
    }

    private ResultActions submit(String path, ObjectNode body) throws Exception {
        return mvc.perform(post("/api/" + path).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)));
    }

    @Test
    void healthReturnsUp() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void productsReturnsIllustrativeCatalog() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].id").value("rd"))
                .andExpect(jsonPath("$[0].baseRate").value(6));
    }

    @Test
    void budgetComputesSurplusAndCoverage() throws Exception {
        submit("budget", profile()).andExpect(status().isOk())
                .andExpect(jsonPath("$.surplus").value(15000))
                .andExpect(jsonPath("$.affordableInvestment").value(5000))
                .andExpect(jsonPath("$.emergencyCoverageMonths").value(3))
                .andExpect(jsonPath("$.reserveWarning").value(false));
    }

    @Test
    void budgetCapsContribution() throws Exception {
        submit("budget", profile().put("salary", 38000)).andExpect(status().isOk())
                .andExpect(jsonPath("$.affordableInvestment").value(3000));
    }

    @Test
    void budgetReportsDeficit() throws Exception {
        submit("budget", profile().put("salary", 30000)).andExpect(status().isOk())
                .andExpect(jsonPath("$.surplus").value(0))
                .andExpect(jsonPath("$.monthlyShortfall").value(5000))
                .andExpect(jsonPath("$.affordableInvestment").value(0));
    }

    @Test
    void budgetWarnsAboutLowEmergencySavings() throws Exception {
        submit("budget", profile().put("emergencySavings", 1000)).andExpect(status().isOk())
                .andExpect(jsonPath("$.reserveWarning").value(true));
    }

    @Test
    void budgetHandlesZeroEssentialExpenses() throws Exception {
        submit("budget", profile().put("expenses", 0).put("emi", 0))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reserveWarning").value(false))
                .andExpect(jsonPath("$.emergencyCoverageMonths").doesNotExist());
    }

    @Test
    void lowRiskProfileExcludesHigherRiskProducts() throws Exception {
        submit("recommendations", profile()).andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible", hasSize(1)))
                .andExpect(jsonPath("$.eligible[0].product.id").value("rd"))
                .andExpect(jsonPath("$.eligible[0].base.finalValue").value(347428.93))
                .andExpect(jsonPath("$.eligible[0].suitabilityScore").value(88))
                .andExpect(jsonPath("$.excluded", hasSize(3)))
                .andExpect(jsonPath("$.disclaimer").isNotEmpty());
    }

    @Test
    void noAffordableInvestmentReturnsNoOptions() throws Exception {
        submit("recommendations", profile().put("salary", 30000))
                .andExpect(status().isOk()).andExpect(jsonPath("$.eligible", hasSize(0)))
                .andExpect(jsonPath("$.excluded", hasSize(4)));
    }

    @Test
    void shortDurationExcludesLongHorizonProducts() throws Exception {
        submit("recommendations", profile().put("months", 1).put("riskTolerance", "HIGH"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.eligible", hasSize(0)));
    }

    @Test
    void highRiskProfileIncludesMarketLossScenario() throws Exception {
        submit("recommendations", profile().put("riskTolerance", "HIGH"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.eligible", hasSize(4)))
                .andExpect(jsonPath("$.eligible[0].suitabilityScore", greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.eligible[?(@.product.id == 'equity')].adverse.profitOrLoss", hasItem(lessThan(0.0))));
    }

    @Test
    void stressReducesSalaryAndInvestmentCapacity() throws Exception {
        submit("stress", stress()).andExpect(status().isOk())
                .andExpect(jsonPath("$.adjustedSalary").value(30000))
                .andExpect(jsonPath("$.baseline.affordableInvestment").value(5000))
                .andExpect(jsonPath("$.stressed.affordableInvestment").value(0))
                .andExpect(jsonPath("$.stressed.monthlyShortfall").value(6000))
                .andExpect(jsonPath("$.stressed.emergencyCoverageMonths").value(3))
                .andExpect(jsonPath("$.investmentReduction").value(5000));
    }

    @Test
    void stressHandlesCompleteSalaryLoss() throws Exception {
        submit("stress", stress().put("salaryReductionPercent", 100)).andExpect(status().isOk())
                .andExpect(jsonPath("$.adjustedSalary").value(0))
                .andExpect(jsonPath("$.stressed.affordableInvestment").value(0));
    }

    @Test
    void monthlyZeroReturnMatchesPrincipal() throws Exception {
        submit("calculate", calculation()).andExpect(status().isOk())
                .andExpect(jsonPath("$.invested").value(300000))
                .andExpect(jsonPath("$.finalValue").value(300000))
                .andExpect(jsonPath("$.profitOrLoss").value(0));
    }

    @Test
    void lumpSumCompoundsAtAnnualRate() throws Exception {
        submit("calculate", calculation().put("amount", 10000).put("months", 24)
                .put("annualRate", 10).put("lumpSum", true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.finalValue").value(12100))
                .andExpect(jsonPath("$.profitOrLoss").value(2100));
    }

    @Test
    void negativeReturnProducesLoss() throws Exception {
        submit("calculate", calculation().put("annualRate", -5)).andExpect(status().isOk())
                .andExpect(jsonPath("$.profitOrLoss", lessThan(0.0)));
    }

    @Test
    void zeroContributionProducesZero() throws Exception {
        submit("calculate", calculation().put("amount", 0)).andExpect(status().isOk())
                .andExpect(jsonPath("$.finalValue").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"budget", "recommendations", "stress", "calculate"})
    void emptyObjectIsRejected(String endpoint) throws Exception {
        submit(endpoint, mapper.createObjectNode()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request"));
    }

    @Test
    void negativeSalaryRejected() throws Exception {
        submit("budget", profile().put("salary", -1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.salary").exists());
    }

    @Test
    void excessiveMoneyPrecisionRejected() throws Exception {
        submit("budget", profile().put("salary", new java.math.BigDecimal("50000.123")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.salary").exists());
    }

    @Test
    void unknownRiskRejected() throws Exception {
        submit("recommendations", profile().put("riskTolerance", "EXTREME"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON or invalid field type"));
    }

    @Test
    void numericRiskRejected() throws Exception {
        submit("recommendations", profile().put("riskTolerance", 2)).andExpect(status().isBadRequest());
    }

    @Test
    void fractionalDurationRejected() throws Exception {
        submit("calculate", calculation().put("months", 1.5)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 361})
    void invalidDurationRejected(int months) throws Exception {
        submit("calculate", calculation().put("months", months)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.months").exists());
    }

    @ParameterizedTest
    @ValueSource(ints = {-100, 101})
    void invalidRateRejected(int rate) throws Exception {
        submit("calculate", calculation().put("annualRate", rate)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.annualRate").exists());
    }

    @Test
    void negativeInvestmentRejected() throws Exception {
        submit("calculate", calculation().put("amount", -1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.amount").exists());
    }

    @Test
    void stressRejectsInvalidSalaryReduction() throws Exception {
        submit("stress", stress().put("salaryReductionPercent", 101)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.salaryReductionPercent").exists());
    }

    @Test
    void stressRejectsInvalidNestedProfile() throws Exception {
        ObjectNode request = stress();
        ((ObjectNode) request.get("profile")).put("salary", -1);
        submit("stress", request).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['profile.salary']").exists());
    }

    @Test
    void malformedJsonRejected() throws Exception {
        mvc.perform(post("/api/budget").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON or invalid field type"));
    }

    @Test
    void unsupportedMethodRejected() throws Exception {
        mvc.perform(get("/api/calculate")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void unsupportedContentTypeRejected() throws Exception {
        mvc.perform(post("/api/budget").contentType(MediaType.TEXT_PLAIN).content("not json"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void unknownEndpointReturnsNotFound() throws Exception {
        mvc.perform(get("/api/not-found")).andExpect(status().isNotFound());
    }
}