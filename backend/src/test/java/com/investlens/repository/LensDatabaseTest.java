package com.investlens.repository;

import com.investlens.entity.UserAccount;
import com.investlens.service.ProductCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "INVESTLENS_VERIFY_POSTGRES", matches = "true")
@Transactional
class LensDatabaseTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ProductCatalog catalog;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private PasswordEncoder encoder;

    @Test
    void connectsToLensAndReadsSeededCatalog() {
        String database = jdbc.queryForObject("select current_database()", String.class);
        assertTrue("lens".equalsIgnoreCase(database));
        assertTrue(catalog.list().stream().anyMatch(product -> "rd".equals(product.id())));
        assertTrue(catalog.list().stream().anyMatch(product -> "equity".equals(product.id())));
    }

    @Test
    void accountCanBeWrittenAndReadBackWithinRolledBackTransaction() {
        String username = "verify_" + UUID.randomUUID().toString().replace("-", "");
        String hash = encoder.encode("transaction-verification-only");
        accounts.saveAndFlush(new UserAccount(username, hash));

        assertEquals(hash, accounts.findByUsername(username).orElseThrow().getPasswordHash());
        // Spring rolls the transaction back after the test. No verification account is retained.
    }
}