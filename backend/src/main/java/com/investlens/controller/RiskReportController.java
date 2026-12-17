package com.investlens.controller;

import com.investlens.dto.RiskScenarioRequest;
import com.investlens.service.RiskReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/reports")
public class RiskReportController {

    private final RiskReportService reports;

    public RiskReportController(RiskReportService reports) {
        this.reports = reports;
    }

    @PostMapping(value = "/risk-pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@Valid @RequestBody RiskScenarioRequest request) throws IOException {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=investlens-risk-report.pdf")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(reports.create(request));
    }
}