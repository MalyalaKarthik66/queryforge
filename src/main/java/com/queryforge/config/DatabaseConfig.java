package com.queryforge.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads application and PostgreSQL JDBC settings from db.properties,
 * with optional environment variable overrides for flexible local setup.
 */
public class DatabaseConfig {
    private final int serverPort;
    private String jdbcUrl;
    private String username;
    private String password;
    private final boolean embeddedFallback;
    private final int embeddedPort;
    private final String embeddedDataDir;
    private final int sandboxTimeoutSeconds;
    private final int sandboxMaxRows;

    public DatabaseConfig() {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (input != null) {
                props.load(input);
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not read db.properties, using default settings: " + e.getMessage());
        }

        this.serverPort = parseIntOrDefault(
                envOrProp("QUERYFORGE_PORT", props.getProperty("server.port", "8080")), 8080);
        this.jdbcUrl = envOrProp("QUERYFORGE_DB_URL",
                props.getProperty("db.url", "jdbc:postgresql://localhost:5432/queryforge"));
        this.username = envOrProp("QUERYFORGE_DB_USER",
                props.getProperty("db.user", "postgres"));
        this.password = envOrProp("QUERYFORGE_DB_PASSWORD",
                props.getProperty("db.password", "postgres"));
        this.embeddedFallback = Boolean.parseBoolean(
                envOrProp("QUERYFORGE_EMBEDDED_FALLBACK", props.getProperty("db.embedded.fallback", "true")));
        this.embeddedPort = parseIntOrDefault(
                envOrProp("QUERYFORGE_EMBEDDED_PORT", props.getProperty("db.embedded.port", "5433")), 5433);
        this.embeddedDataDir = envOrProp("QUERYFORGE_EMBEDDED_DATA_DIR",
                props.getProperty("db.embedded.dataDir", "data/pgdata"));
        this.sandboxTimeoutSeconds = parseIntOrDefault(
                props.getProperty("sandbox.timeoutSeconds", "3"), 3);
        this.sandboxMaxRows = parseIntOrDefault(
                props.getProperty("sandbox.maxRows", "500"), 500);
    }

    private String envOrProp(String envKey, String defaultValue) {
        String envVal = System.getenv(envKey);
        return (envVal != null && !envVal.isBlank()) ? envVal.trim() : defaultValue;
    }

    private int parseIntOrDefault(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public int getServerPort() {
        return serverPort;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public void setJdbcUrl(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isEmbeddedFallback() {
        return embeddedFallback;
    }

    public int getEmbeddedPort() {
        return embeddedPort;
    }

    public String getEmbeddedDataDir() {
        return embeddedDataDir;
    }

    public int getSandboxTimeoutSeconds() {
        return sandboxTimeoutSeconds;
    }

    public int getSandboxMaxRows() {
        return sandboxMaxRows;
    }
}
