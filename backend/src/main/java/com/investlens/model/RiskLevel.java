package com.investlens.model;

public enum RiskLevel {
    LOW(0),
    MEDIUM(1),
    HIGH(2);

    private final int level;

    RiskLevel(int level) {
        this.level = level;
    }

    public int level() {
        return level;
    }
}