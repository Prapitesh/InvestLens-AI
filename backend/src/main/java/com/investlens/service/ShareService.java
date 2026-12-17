package com.investlens.service;

import com.investlens.dto.ShareRequest;
import com.investlens.dto.SharedRiskSummary;
import com.investlens.entity.SharedResult;
import com.investlens.repository.SharedResultRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

@Service
public class ShareService {

    private final SharedResultRepository shares;
    private final RiskScenarioService risk;

    public ShareService(SharedResultRepository shares, RiskScenarioService risk) {
        this.shares = shares;
        this.risk = risk;
    }

    public SharedRiskSummary create(String username, ShareRequest request) {
        var result = risk.simulate(request.scenario());
        var saved = shares.save(new SharedResult(UUID.randomUUID().toString(), username,
                Instant.now().plus(Duration.ofHours(24)), result.scenario(), result.finalPortfolio(),
                result.realFinalPortfolio(), result.maximumDrawdownPercent(), result.nominalP10(), result.nominalP90()));
        return summary(saved);
    }

    public SharedRiskSummary read(String id) {
        return summary(active(id));
    }

    public void revoke(String username, String id) {
        SharedResult share = active(id);
        if (!share.getOwnerUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Share not found");
        }
        shares.delete(share);
    }

    private SharedResult active(String id) {
        return shares.findById(id).filter(result -> Instant.now().isBefore(result.getExpiresAt()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Share not found or expired"));
    }

    private SharedRiskSummary summary(SharedResult result) {
        return new SharedRiskSummary(result.getId(), result.getExpiresAt(), "SIMULATED",
                result.getScenario(), result.getFinalPortfolio(), result.getRealFinalPortfolio(),
                result.getMaximumDrawdownPercent(), result.getNominalP10(), result.getNominalP90(),
                "Read-only scenario summary; financial estimates remain hypothetical. Anyone with the local link can read it until expiry.");
    }
}