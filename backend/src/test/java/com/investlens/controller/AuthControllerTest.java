package com.investlens.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.investlens.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
class AuthControllerTest {

    private static final String PASSWORD = "test-only-password-123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UserAccountRepository repository;

    @Autowired
    private PasswordEncoder encoder;

    @Test
    void registrationHashesPasswordAndIssuesToken() throws Exception {
        String username = username();
        String token = token(auth("register", username, PASSWORD).andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(jsonPath("$.passwordHash").doesNotExist()));
        String hash = repository.findByUsername(username).orElseThrow().getPasswordHash();
        assertNotEquals(PASSWORD, hash);
        assertTrue(encoder.matches(PASSWORD, hash));

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value(username));
        mvc.perform(post("/api/calculate").header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":10000,\"months\":24,\"annualRate\":10,\"lumpSum\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.finalValue").value(12100));
    }

    @Test
    void unauthenticatedRequestsCannotAccessFinancialEndpoints() throws Exception {
        mvc.perform(post("/api/budget").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthAndProductsRemainPublic() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        mvc.perform(get("/api/products")).andExpect(status().isOk());
    }

    @Test
    void duplicateUsernamesAreRejectedCaseInsensitively() throws Exception {
        String username = username();
        auth("register", username, PASSWORD).andExpect(status().isCreated());
        auth("register", username.toUpperCase(java.util.Locale.ROOT), PASSWORD)
                .andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordAndUnknownUserAreRejected() throws Exception {
        String username = username();
        auth("register", username, PASSWORD).andExpect(status().isCreated());
        auth("login", username, "wrong-password").andExpect(status().isUnauthorized());
        auth("login", username(), PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void loginRotatesTokenAndLogoutRevokesIt() throws Exception {
        String username = username();
        String first = token(auth("register", username, PASSWORD).andExpect(status().isCreated()));
        String second = token(auth("login", username, PASSWORD).andExpect(status().isOk()));
        assertNotEquals(first, second);
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(first)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, bearer(second)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(second)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidUsernameAndShortPasswordRejected() throws Exception {
        auth("register", "bad user", "short").andExpect(status().isBadRequest());
    }

    @Test
    void localFrontendCorsAllowedAndExternalOriginRejected() throws Exception {
        mvc.perform(options("/api/budget").header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
                mvc.perform(options("/api/budget").header(HttpHeaders.ORIGIN, "http://127.0.0.1:5174")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://127.0.0.1:5174"));
        mvc.perform(options("/api/budget").header(HttpHeaders.ORIGIN, "https://example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    private ResultActions auth(String endpoint, String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/" + endpoint).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("username", username, "password", password))));
    }

    private String token(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String username() {
        return "test_" + UUID.randomUUID().toString().replace("-", "");
    }
}