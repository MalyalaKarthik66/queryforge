package com.queryforge.config;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central JDBC connection manager for PostgreSQL.
 *
 * Design decision (for interviews):
 * Rather than pulling in a complex ORM/framework, we use standard JDBC
 * (DriverManager.getConnection) directly so every SQL query, transaction,
 * PreparedStatement, and ResultSet lifecycle is 100% transparent.
 */
public class DatabaseConnectionManager {
    private final DatabaseConfig config;
    private EmbeddedPostgresStarter embeddedStarter;
    private boolean usingEmbedded = false;

    public DatabaseConnectionManager(DatabaseConfig config) {
        this.config = config;
    }

    /**
     * Verifies PostgreSQL JDBC connectivity at startup.
     * Tries the configured external PostgreSQL server first; if unavailable and
     * fallback is enabled, launches the persistent local PostgreSQL instance.
     */
    public void initialize() throws SQLException {
        // Explicitly register/verify the PostgreSQL JDBC driver
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL JDBC Driver not found on classpath.", e);
        }

        // Attempt connecting to configured PostgreSQL first
        try (Connection conn = DriverManager.getConnection(
                config.getJdbcUrl(), config.getUsername(), config.getPassword())) {
            if (conn.isValid(2)) {
                System.out.println("[DB] Connected to PostgreSQL at: " + config.getJdbcUrl());
                return;
            }
        } catch (SQLException externalError) {
            if (!config.isEmbeddedFallback()) {
                throw new SQLException("Could not connect to PostgreSQL at " + config.getJdbcUrl()
                        + " and embedded fallback is disabled.", externalError);
            }
            System.out.println("[DB] No external PostgreSQL found at " + config.getJdbcUrl()
                    + ". Starting persistent local PostgreSQL server in ./" + config.getEmbeddedDataDir() + " ...");
        }

        // Launch persistent local PostgreSQL instance
        try {
            this.embeddedStarter = new EmbeddedPostgresStarter();
            String localUrl = embeddedStarter.startAndGetJdbcUrl(
                    config.getEmbeddedPort(), config.getEmbeddedDataDir());
            config.setJdbcUrl(localUrl);
            config.setUsername("postgres");
            config.setPassword("postgres");
            this.usingEmbedded = true;
            System.out.println("[DB] Local persistent PostgreSQL started at: " + localUrl);
        } catch (IOException e) {
            throw new SQLException("Failed to start local PostgreSQL instance.", e);
        }
    }

    /**
     * Opens a new JDBC Connection to PostgreSQL.
     * Callers MUST close the connection using try-with-resources.
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                config.getJdbcUrl(), config.getUsername(), config.getPassword());
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    public boolean isUsingEmbedded() {
        return usingEmbedded;
    }

    public void shutdown() {
        if (embeddedStarter != null) {
            System.out.println("[DB] Stopping local PostgreSQL server gracefully (data preserved)...");
            embeddedStarter.stop();
        }
    }
}
