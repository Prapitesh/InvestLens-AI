package com.investlens.service;

import com.investlens.dto.RiskScenarioRequest;
import com.investlens.dto.RiskScenarioResult;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Service
public class RiskReportService {

    private final RiskScenarioService scenarios;

    public RiskReportService(RiskScenarioService scenarios) {
        this.scenarios = scenarios;
    }

    public byte[] create(RiskScenarioRequest request) throws IOException {
        var result = scenarios.simulate(request);
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            var font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            var bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.setNonStrokingColor(new Color(15, 45, 55));
                content.addRect(0, 740, page.getMediaBox().getWidth(), 102);
                content.fill();
                content.setNonStrokingColor(Color.WHITE);
                line(content, bold, 24, 795, "InvestLens");
                line(content, font, 12, 770, "Risk report | " + result.scenario() + " | SIMULATED");
                content.setNonStrokingColor(new Color(25, 41, 48));
                List<String> metrics = List.of(
                        "Baseline final value: " + money(result.baselineFinalPortfolio()),
                        "Stress final value: " + money(result.finalPortfolio()),
                        "Inflation-adjusted final value: " + money(result.realFinalPortfolio()),
                        "Portfolio drawdown: " + result.maximumDrawdownPercent() + "%",
                        "Market shock recovery: " + recoveryLabel(result),
                        "Emergency savings remaining: " + money(result.remainingEmergencySavings()),
                        "Unfunded essential expenses: " + money(result.unfundedExpenses()),
                        "Simulated P10 / P50 / P90:",
                        money(result.nominalP10()) + " / " + money(result.nominalP50()) + " / " + money(result.nominalP90()));
                float y = 704;
                for (String metric : metrics) {
                    line(content, font, 11, y, metric);
                    y -= 23;
                }
                line(content, bold, 14, 475, "Assumptions");
                y = 452;
                for (String key : List.of("annualReturnPercent", "annualVolatilityPercent", "oneTimeMarketShockPercent",
                        "salaryReductionPercent", "disruptionMonths", "oneTimeEmergencyExpense", "annualInflationPercent", "paths", "seed")) {
                    line(content, font, 10, y, key + ": " + result.assumptions().get(key));
                    y -= 16;
                }
                line(content, bold, 13, 276, "What could invalidate this result");
                line(content, font, 10, 251, "Actual returns, correlations, inflation and salary recovery may differ.");
                line(content, font, 10, 234, "No fees, taxes, defaults or forced portfolio liquidation are modeled.");
                line(content, font, 10, 217, "Percentiles are simulations, not guarantees or calibrated confidence intervals.");
                line(content, font, 10, 200, "Educational analysis only. Verify actual product terms and risks.");
            }
            document.save(bytes);
            return bytes.toByteArray();
        }
    }

    private String recoveryLabel(RiskScenarioResult result) {
        if (result.recoveryMonths() != null) {
            int months = result.recoveryMonths();
            return months + (months == 1 ? " month" : " months");
        }
        Number shock = (Number) result.assumptions().get("oneTimeMarketShockPercent");
        return shock.doubleValue() > 0 ? "Not recovered within horizon" : "Not applicable (no market shock)";
    }

    private String money(double amount) {
        return String.format(Locale.ROOT, "INR %,.2f", amount);
    }

    private void line(PDPageContentStream content, PDType1Font font, float size, float y, String text) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(42, y);
        content.showText(text);
        content.endText();
    }
}