package com.investlens.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class InvestmentControllerTest {
    @Autowired MockMvc mvc;

    @Test void healthWorks() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }

    @Test void recommendationsWork() throws Exception {
        mvc.perform(post("/api/recommendations").contentType(MediaType.APPLICATION_JSON).content("""
            {"salary":50000,"expenses":25000,"emi":5000,"monthlyReserve":5000,
             "emergencySavings":90000,"desiredMonthlyInvestment":5000,"months":60,
             "riskTolerance":"LOW","needsEarlyWithdrawal":true}
            """)).andExpect(status().isOk()).andExpect(jsonPath("$.eligible[0].product.id").value("rd"));
    }

    @Test void rejectsInvalidRequest() throws Exception {
        mvc.perform(post("/api/budget").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.salary").exists());
    }
}
