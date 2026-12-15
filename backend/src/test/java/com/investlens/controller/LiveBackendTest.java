package com.investlens.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.investlens.repository.UserAccountRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "INVESTLENS_VERIFY_LIVE", matches = "true")
class LiveBackendTest {

    private static final String PROFILE = """
            {"salary":50000,"expenses":25000,"emi":5000,"monthlyReserve":5000,
             "emergencySavings":90000,"desiredMonthlyInvestment":5000,"months":60,
             "riskTolerance":"LOW","needsEarlyWithdrawal":true}
            """;

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UserAccountRepository accounts;

    @Test
    void completeHttpWorkflowUsesPostgresAndLocalAi() throws Exception {
        String username = "e2e_" + UUID.randomUUID().toString().replace("-", "");
        String credentials = mapper.writeValueAsString(Map.of(
                "username", username, "password", UUID.randomUUID().toString()));
        String token = null;
        try {
            JsonNode health = get("/api/health", null, 200);
            assertEquals("UP", health.path("status").asText());
            assertEquals("PostgreSQL", health.path("database").asText());
            assertTrue(get("/api/products", null, 200).size() >= 4);
            assertEquals(2, get("/api/providers?productId=rd", null, 200).size());

            JsonNode registered = post("/api/auth/register", credentials, null, 201);
            assertEquals(username, registered.path("username").asText());
            token = registered.path("token").asText();
            assertFalse(token.isBlank());
            String firstToken = token;
            assertTrue(accounts.findByUsername(username).isPresent());

            token = post("/api/auth/login", credentials, null, 200).path("token").asText();
            get("/api/auth/me", firstToken, 401);
            assertEquals(username, get("/api/auth/me", token, 200).path("username").asText());

            post("/api/budget", PROFILE, null, 401);
            assertEquals(5000, post("/api/budget", PROFILE, token, 200)
                    .path("affordableInvestment").asInt());
            assertEquals("rd", post("/api/recommendations", PROFILE, token, 200)
                    .path("eligible").get(0).path("product").path("id").asText());
            assertEquals(30000, post("/api/stress", "{\"profile\":" + PROFILE
                    + ",\"salaryReductionPercent\":40,\"emergencyExpense\":1000}", token, 200)
                    .path("adjustedSalary").asInt());
            assertEquals(12100, post("/api/calculate", """
                    {"amount":10000,"months":24,"annualRate":10,"lumpSum":true}
                    """, token, 200).path("finalValue").asInt());
            assertEquals(2000, post("/api/simulations/monte-carlo", """
                    {"amount":10000,"months":12,"lumpSum":true,"expectedAnnualReturn":10,
                     "annualVolatility":0,"annualInflation":0,"goalInTodaysMoney":9000,"seed":42}
                    """, token, 200).path("paths").asInt());
            assertEquals(10780, post("/api/simulations/withdrawal", """
                    {"amount":10000,"plannedMonths":24,"withdrawalMonth":12,
                     "annualRate":10,"withdrawalPenaltyPercent":2,"lumpSum":true}
                    """, token, 200).path("netWithdrawal").asInt());
            assertEquals(5000, post("/api/portfolio/allocate", "{\"profile\":" + PROFILE + "}",
                    token, 200).path("monthlyInvestment").asInt());

            ResponseEntity<byte[]> pdf = http.exchange("/api/reports/pdf", HttpMethod.POST,
                    new HttpEntity<>(PROFILE, headers(token)), byte[].class);
            assertEquals(200, pdf.getStatusCode().value());
            assertEquals(MediaType.APPLICATION_PDF, pdf.getHeaders().getContentType());
            assertNotNull(pdf.getBody());
            try (PDDocument document = Loader.loadPDF(pdf.getBody())) {
                assertTrue(new PDFTextStripper().getText(document).contains("347428.93"));
            }

            JsonNode ai = post("/api/ai/explain", "{\"profile\":" + PROFILE
                    + ",\"question\":\"How does a mutual fund SIP differ from a bank recurring deposit?\"}",
                    token, 200);
            assertTrue(ai.path("generatedByAi").asBoolean(), "Local Ollama must generate a live response");
            assertFalse(ai.path("answer").asText().isBlank());
            assertTrue(ai.path("answer").asText().matches("(?s).*[.!?]$"));
            assertTrue(ai.path("sources").size() > 0);
            assertEquals(5000, ai.path("analysis").path("budget").path("affordableInvestment").asInt());
            assertFalse(ai.path("groundedSummary").asText().isBlank());
            System.out.println("Synthetic-profile live AI explanation: " + ai.path("answer").asText());

            ResponseEntity<String> logout = http.exchange("/api/auth/logout", HttpMethod.POST,
                    new HttpEntity<>(headers(token)), String.class);
            assertEquals(204, logout.getStatusCode().value());
            get("/api/auth/me", token, 401);
            token = null;
        } finally {
            if (token != null) {
                http.exchange("/api/auth/logout", HttpMethod.POST,
                        new HttpEntity<>(headers(token)), String.class);
            }
            accounts.findByUsername(username).ifPresent(accounts::delete);
        }
        assertTrue(accounts.findByUsername(username).isEmpty());
    }

    private JsonNode get(String path, String token, int expectedStatus) throws Exception {
        ResponseEntity<String> response = http.exchange(path, HttpMethod.GET,
                new HttpEntity<>(headers(token)), String.class);
        return parse(response, path, expectedStatus);
    }

    private JsonNode post(String path, String body, String token, int expectedStatus) throws Exception {
        ResponseEntity<String> response = http.exchange(path, HttpMethod.POST,
                new HttpEntity<>(body, headers(token)), String.class);
        return parse(response, path, expectedStatus);
    }

    private JsonNode parse(ResponseEntity<String> response, String path, int expectedStatus) throws Exception {
        assertEquals(expectedStatus, response.getStatusCode().value(), path);
        assertNotNull(response.getBody(), path);
        return mapper.readTree(response.getBody());
    }

    private HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }
}