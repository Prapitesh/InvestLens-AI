package com.investlens.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "shared_results")
public class SharedResult {

    @Id
    @Column(length = 36)
    private String id;
    @Column(nullable = false, length = 40)
    private String ownerUsername;
    @Column(nullable = false)
    private Instant expiresAt;
    @Column(nullable = false, length = 40)
    private String scenario;
    private double finalPortfolio;
    private double realFinalPortfolio;
    private double maximumDrawdownPercent;
    private double nominalP10;
    private double nominalP90;

    protected SharedResult() {
    }

    public SharedResult(String id, String ownerUsername, Instant expiresAt, String scenario,
                        double finalPortfolio, double realFinalPortfolio, double maximumDrawdownPercent,
                        double nominalP10, double nominalP90) {
        this.id = id;
        this.ownerUsername = ownerUsername;
        this.expiresAt = expiresAt;
        this.scenario = scenario;
        this.finalPortfolio = finalPortfolio;
        this.realFinalPortfolio = realFinalPortfolio;
        this.maximumDrawdownPercent = maximumDrawdownPercent;
        this.nominalP10 = nominalP10;
        this.nominalP90 = nominalP90;
    }

    public String getId() {
        return id;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getScenario() {
        return scenario;
    }

    public double getFinalPortfolio() {
        return finalPortfolio;
    }

    public double getRealFinalPortfolio() {
        return realFinalPortfolio;
    }

    public double getMaximumDrawdownPercent() {
        return maximumDrawdownPercent;
    }

    public double getNominalP10() {
        return nominalP10;
    }

    public double getNominalP90() {
        return nominalP90;
    }
}