package com.investlens.service;

import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@Service
public class DatabaseHealthService {

    private final DataSource dataSource;

    public DatabaseHealthService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public HealthResult check() {
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.isValid(3)) {
                return new HealthResult("DOWN", "unavailable");
            }
            return new HealthResult("UP", connection.getMetaData().getDatabaseProductName());
        } catch (SQLException exception) {
            return new HealthResult("DOWN", "unavailable");
        }
    }

    public record HealthResult(String status, String database) {
    }
}