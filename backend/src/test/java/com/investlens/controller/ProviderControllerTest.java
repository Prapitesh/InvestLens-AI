package com.investlens.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class ProviderControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void directoryIncludesSourceLinksAndDate() throws Exception {
        mvc.perform(get("/api/providers")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].officialUrl").value("https://groww.in/mutual-funds/start-sip"))
                .andExpect(jsonPath("$[0].sourceCheckedOn").value("2026-12-15"));
    }

    @Test
    void recurringDepositsReturnBanksOnly() throws Exception {
        mvc.perform(get("/api/providers").param("productId", "rd")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].category").value("BANK_DEPOSIT"));
    }

    @Test
    void mutualFundProvidersAreSeparatedFromBanks() throws Exception {
        mvc.perform(get("/api/providers").param("productId", "equity")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].category").value("MUTUAL_FUNDS"));
    }

    @Test
    void unknownProductReturnsEmptyDirectory() throws Exception {
        mvc.perform(get("/api/providers").param("productId", "unknown")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}