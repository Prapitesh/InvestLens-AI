package com.investlens.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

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
class SimulationControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String SIMULATION = """
            {"amount":10000,"months":12,"lumpSum":true,"expectedAnnualReturn":10,
             "annualVolatility":0,"annualInflation":10,"goalInTodaysMoney":9000,"seed":42}
            """;

    private static final String WITHDRAWAL = """
            {"amount":10000,"plannedMonths":24,"withdrawalMonth":12,
             "annualRate":10,"withdrawalPenaltyPercent":2,"lumpSum":true}
            """;

    private ResultActions submit(String path, String body) throws Exception {
        return mvc.perform(post("/api/simulations/" + path)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void zeroVolatilityProducesDeterministicInflationAdjustedResult() throws Exception {
        submit("monte-carlo", SIMULATION).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths").value(2000))
                .andExpect(jsonPath("$.nominalP10").value(11000))
                .andExpect(jsonPath("$.nominalMedian").value(11000))
                .andExpect(jsonPath("$.nominalP90").value(11000))
                .andExpect(jsonPath("$.realMedian").value(10000))
                .andExpect(jsonPath("$.futureNominalGoal").value(9900))
                .andExpect(jsonPath("$.goalAchievementProbabilityPercent").value(100))
                .andExpect(jsonPath("$.nominalLossProbabilityPercent").value(0));
    }

    @Test
    void seededSimulationIsReproducible() throws Exception {
        String body = SIMULATION.replace("\"annualVolatility\":0", "\"annualVolatility\":20");
        String first = submit("monte-carlo", body).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String second = submit("monte-carlo", body).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(first, second);
    }

    @Test
    void negativeDeterministicReturnAlwaysLoses() throws Exception {
        submit("monte-carlo", SIMULATION.replace("\"expectedAnnualReturn\":10", "\"expectedAnnualReturn\":-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nominalLossProbabilityPercent").value(100));
    }

    @Test
    void invalidVolatilityRejected() throws Exception {
        submit("monte-carlo", SIMULATION.replace("\"annualVolatility\":0", "\"annualVolatility\":101"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.annualVolatility").exists());
    }

    @Test
    void withdrawalAppliesIllustrativePenalty() throws Exception {
        submit("withdrawal", WITHDRAWAL).andExpect(status().isOk())
                .andExpect(jsonPath("$.plannedProjection.finalValue").value(12100))
                .andExpect(jsonPath("$.earlyProjection.finalValue").value(11000))
                .andExpect(jsonPath("$.illustrativePenalty").value(220))
                .andExpect(jsonPath("$.netWithdrawal").value(10780))
                .andExpect(jsonPath("$.netProfitOrLoss").value(780));
    }

    @Test
    void maturityDoesNotApplyEarlyPenalty() throws Exception {
        submit("withdrawal", WITHDRAWAL.replace("\"withdrawalMonth\":12", "\"withdrawalMonth\":24"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.illustrativePenalty").value(0));
    }

    @Test
    void withdrawalAfterMaturityRejected() throws Exception {
        submit("withdrawal", WITHDRAWAL.replace("\"withdrawalMonth\":12", "\"withdrawalMonth\":25"))
                .andExpect(status().isBadRequest());
    }
}