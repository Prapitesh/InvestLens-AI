package com.investlens.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
@WithMockUser
class AiAndReportControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private ChatModel chatModel;

    private ObjectNode profile() {
        return mapper.createObjectNode()
                .put("salary", 50000).put("expenses", 25000).put("emi", 5000)
                .put("monthlyReserve", 5000).put("emergencySavings", 90000)
                .put("desiredMonthlyInvestment", 5000).put("months", 60)
                .put("riskTolerance", "LOW").put("needsEarlyWithdrawal", true);
    }

    private ObjectNode question(String text) {
        ObjectNode node = mapper.createObjectNode().put("question", text);
        node.set("profile", profile());
        return node;
    }

    @Test
    void aiResponseIncludesRetrievedSourcesAndComputedData() throws Exception {
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(
                List.of(new Generation(new AssistantMessage("Consider risk and affordability.")))));
        mvc.perform(post("/api/ai/explain").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(question("What is SIP and mutual fund risk?"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.generatedByAi").value(true))
                .andExpect(jsonPath("$.answer").value("Consider risk and affordability."))
                .andExpect(jsonPath("$.sources[0].url").exists())
                .andExpect(jsonPath("$.analysis.budget.affordableInvestment").value(5000));
    }

    @Test
    void localModelFailureReturnsLabeledDeterministicFallback() throws Exception {
        when(chatModel.call(any(Prompt.class))).thenThrow(new IllegalStateException("Offline test"));
        mvc.perform(post("/api/ai/explain").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(question("Are bank deposits safe?"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.generatedByAi").value(false))
                .andExpect(jsonPath("$.answer", containsString("INR 5000")))
                .andExpect(jsonPath("$.sources[0].url").value("https://www.dicgc.org.in/FAQs"));
    }

    @Test
    void truncatedAnswerKeepsOnlyCompleteSentences() throws Exception {
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(
                List.of(new Generation(new AssistantMessage("Mutual funds carry market risk. Bank deposits")))));
        mvc.perform(post("/api/ai/explain").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(question("Compare SIP and RD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.generatedByAi").value(true))
                .andExpect(jsonPath("$.answer").value("Mutual funds carry market risk."));
    }

    @Test
    void incompleteAnswerUsesGroundedFallback() throws Exception {
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(
                List.of(new Generation(new AssistantMessage("An incomplete sentence")))));
        mvc.perform(post("/api/ai/explain").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(question("What is SIP?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.generatedByAi").value(false))
                .andExpect(jsonPath("$.answer", containsString("INR 5000")));
    }

    @Test
    void blankQuestionRejected() throws Exception {
        mvc.perform(post("/api/ai/explain").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(question(" "))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pdfReportContainsActualComputedFigures() throws Exception {
        byte[] bytes = mvc.perform(post("/api/reports/pdf").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(profile())))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("investlens-report.pdf")))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsByteArray();
        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertEquals(1, document.getNumberOfPages());
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("InvestLens AI"));
            assertTrue(text.contains("347428.93"));
            assertTrue(text.contains("not current financial offers"));
        }
    }

    @Test
    void reportHandlesNoEligibleProducts() throws Exception {
        byte[] bytes = mvc.perform(post("/api/reports/pdf").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(profile().put("salary", 0))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertTrue(new PDFTextStripper().getText(document).contains("No catalog products"));
        }
    }

    @Test
    void invalidReportProfileRejected() throws Exception {
        mvc.perform(post("/api/reports/pdf").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}