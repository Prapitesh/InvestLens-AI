package com.investlens.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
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
class AdvancedFlowControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private static final String PROFILE = """
            {"salary":50000,"expenses":25000,"emi":5000,"monthlyReserve":5000,
             "emergencySavings":90000,"desiredMonthlyInvestment":5000,"months":60,
             "riskTolerance":"HIGH","needsEarlyWithdrawal":true}
            """;

    private static final String SCENARIO = "{\"profile\":" + PROFILE + ",\"scenario\":\"MARKET_CRASH\","
            + "\"startingPortfolio\":100000,\"emergencyExpense\":40000,\"disruptionMonths\":3,"
            + "\"annualInflation\":6,\"currentWeights\":{\"equity\":100}}";

    private String demoToken() throws Exception {
        String body = mvc.perform(post("/api/demo/start")).andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("demo_investlens"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).get("token").asText();
    }

    @Test
    void demoPresetsAndReservedAccount() throws Exception {
        mvc.perform(get("/api/demo/presets")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, demoToken()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("demo_investlens"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo_investlens\",\"password\":\"example-password\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentDemoSessionsAreIndependentAndCannotRevokeEachOthersShares() throws Exception {
        String first = demoToken();
        String second = demoToken();
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, first))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("demo_investlens"));
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, second))
                .andExpect(status().isOk());
        String response = mvc.perform(post("/api/share").header(HttpHeaders.AUTHORIZATION, first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scenario\":" + SCENARIO + ",\"consent\":true}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String id = mapper.readTree(response).get("id").asText();
        mvc.perform(post("/api/share/" + id + "/revoke").header(HttpHeaders.AUTHORIZATION, second))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, second))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, second))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, first))
                .andExpect(status().isOk());
        mvc.perform(post("/api/share/" + id + "/revoke").header(HttpHeaders.AUTHORIZATION, first))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, first))
                .andExpect(status().isNoContent());
    }

    @Test
    void evidenceHasCitationsAndRejectsUnsupportedQueries() throws Exception {
        String token = demoToken();
        mvc.perform(post("/api/ai/evidence").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profile\":" + PROFILE + ",\"question\":\"sip versus rd\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.supported").value(true))
                .andExpect(jsonPath("$.citations[0].url").exists())
                .andExpect(jsonPath("$.citations[0].sourceCheckedOn").value("2026-12-17"))
                .andExpect(jsonPath("$.whyThisResult[0]").exists())
                .andExpect(jsonPath("$.whatCouldInvalidate[0]").exists());
        mvc.perform(post("/api/ai/evidence").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profile\":" + PROFILE + ",\"question\":\"Which stock will double tomorrow?\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.supported").value(false))
                .andExpect(jsonPath("$.citations.length()").value(0));
    }

    @Test
    void explicitConsentAndReadOnlyShareWithRevocation() throws Exception {
        String token = demoToken();
        mvc.perform(post("/api/share").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scenario\":" + SCENARIO + ",\"consent\":false}"))
                .andExpect(status().isBadRequest());
        String response = mvc.perform(post("/api/share").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scenario\":" + SCENARIO + ",\"consent\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getContentAsString();
        String id = mapper.readTree(response).get("id").asText();
        mvc.perform(get("/api/share/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.scenario").value("MARKET_CRASH"))
                .andExpect(jsonPath("$.ownerUsername").doesNotExist())
                .andExpect(jsonPath("$.profile").doesNotExist());
        mvc.perform(post("/api/share/" + id + "/revoke")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/share/" + id + "/revoke").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/share/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void riskReportContainsScenarioAndLimitations() throws Exception {
        byte[] bytes = mvc.perform(post("/api/reports/risk-pdf").header(HttpHeaders.AUTHORIZATION, demoToken())
                        .contentType(MediaType.APPLICATION_JSON).content(SCENARIO))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var document = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("MARKET_CRASH"));
            assertTrue(text.contains("SIMULATED"));
            assertTrue(text.contains("What could invalidate"));
        }
    }

    @Test
    void jobLossRiskReportUsesCurrentBrandingAndNoShockRecoveryLabel() throws Exception {
        byte[] bytes = mvc.perform(post("/api/reports/risk-pdf").header(HttpHeaders.AUTHORIZATION, demoToken())
                        .contentType(MediaType.APPLICATION_JSON).content(SCENARIO.replace("MARKET_CRASH", "JOB_LOSS")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var document = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("InvestLens"));
            assertTrue(!text.contains("InvestLens AI"));
            assertTrue(text.contains("Not applicable (no market shock)"));
        }
    }
}