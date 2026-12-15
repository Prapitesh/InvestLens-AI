package com.investlens.service;

import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DatabaseHealthServiceTest {

    @Test
    void reportsActualDatabaseAndClosesConnection() throws SQLException {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.isValid(3)).thenReturn(true);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getDatabaseProductName()).thenReturn("PostgreSQL");

        assertEquals(new DatabaseHealthService.HealthResult("UP", "PostgreSQL"),
                new DatabaseHealthService(source).check());
        verify(connection).close();
    }

    @Test
    void unavailableDatabaseReportsDownWithoutLeakingError() throws SQLException {
        DataSource source = mock(DataSource.class);
        when(source.getConnection()).thenThrow(new SQLException("Connection failed"));

        assertEquals(new DatabaseHealthService.HealthResult("DOWN", "unavailable"),
                new DatabaseHealthService(source).check());
    }

    @Test
    void invalidConnectionReportsDown() throws SQLException {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.isValid(3)).thenReturn(false);

        assertEquals("DOWN", new DatabaseHealthService(source).check().status());
        verify(connection).close();
    }
}