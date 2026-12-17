package com.investlens.service;

import com.investlens.dto.AuthResponse;
import com.investlens.dto.DemoPreset;
import com.investlens.dto.FinancialProfile;
import com.investlens.entity.UserAccount;
import com.investlens.model.RiskLevel;
import com.investlens.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DemoService {

    public static final String USERNAME = "demo_investlens";
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public DemoService(UserAccountRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    public synchronized void seed() {
        if (users.findByUsername(USERNAME).isEmpty()) {
            users.saveAndFlush(new UserAccount(USERNAME, encoder.encode(UUID.randomUUID().toString())));
        }
    }

    public AuthResponse start() {
        seed();
        var token = tokens.issue("demo:" + UUID.randomUUID().toString().replace("-", ""));
        return new AuthResponse(USERNAME, token.token(), token.expiresAt());
    }

    public static String displayUsername(String principal) {
        return principal.startsWith("demo:") ? USERNAME : principal;
    }

    public List<DemoPreset> presets() {
        return List.of(
                preset("student", "Student", 18000, 12000, 0, 2000, 24000, 2000, 36,
                        RiskLevel.LOW, 10000, Map.of("rd", bd(100))),
                preset("first-job", "First job", 50000, 25000, 5000, 5000, 90000, 10000, 60,
                        RiskLevel.HIGH, 100000, Map.of("equity", bd(60), "rd", bd(40))),
                preset("family", "Family", 100000, 50000, 18000, 12000, 240000, 15000, 120,
                        RiskLevel.MEDIUM, 300000, Map.of("hybrid", bd(50), "rd", bd(50))),
                preset("retirement", "Near retirement", 85000, 45000, 0, 10000, 360000, 15000, 60,
                        RiskLevel.LOW, 1500000, Map.of("rd", bd(100))));
    }

    private DemoPreset preset(String id, String label, int salary, int expenses, int emi, int reserve,
                              int savings, int desired, int months, RiskLevel risk, int starting,
                              Map<String, BigDecimal> weights) {
        return new DemoPreset(id, label, new FinancialProfile(bd(salary), bd(expenses), bd(emi), bd(reserve),
                bd(savings), bd(desired), months, risk, true), bd(starting), weights);
    }

    private BigDecimal bd(int amount) {
        return BigDecimal.valueOf(amount);
    }
}