package com.queryforge.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Loads application and PostgreSQL JDBC settings from db.properties,
 * with environment variable overrides for both local dev and cloud deployment
 * (Vercel Functions + Neon Postgres via DATABASE_URL / PORT).
 */
public class DatabaseConfig {
    private final int serverPort;
    private final String bindHost;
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

        // Cloud platforms (Vercel / Docker) inject PORT; local dev defaults to 8080
        String portStr = firstNonBlank(
                System.getenv("PORT"),
                System.getenv("QUERYFORGE_PORT"),
                props.getProperty("server.port", "8080"));
        this.serverPort = parseIntOrDefault(portStr, 8080);

        boolean isCloud = System.getenv("PORT") != null || System.getenv("VERCEL") != null;
        this.bindHost = isCloud ? "0.0.0.0" : "127.0.0.1";

        // Support standard Neon / Vercel Postgres connection URLs (prefer direct unpooled URL for JDBC transactions)
        String cloudPgUrl = firstNonBlank(
                System.getenv("DATABASE_URL_UNPOOLED"),
                System.getenv("POSTGRES_URL_NON_POOLING"),
                System.getenv("DATABASE_URL"),
                System.getenv("POSTGRES_URL"));

        if (cloudPgUrl != null && (cloudPgUrl.startsWith("postgres://") || cloudPgUrl.startsWith("postgresql://"))) {
            ParsedPgUrl parsed = parsePostgresUri(cloudPgUrl);
            this.jdbcUrl = parsed.jdbcUrl;
            this.username = parsed.username;
            this.password = parsed.password;
            this.embeddedFallback = false;
        } else {
            this.jdbcUrl = envOrProp("QUERYFORGE_DB_URL",
                    props.getProperty("db.url", "jdbc:postgresql://localhost:5432/queryforge"));
            this.username = envOrProp("QUERYFORGE_DB_USER",
                    props.getProperty("db.user", "postgres"));
            this.password = envOrProp("QUERYFORGE_DB_PASSWORD",
                    props.getProperty("db.password", "postgres"));
            this.embeddedFallback = !isCloud && Boolean.parseBoolean(
                    envOrProp("QUERYFORGE_EMBEDDED_FALLBACK", props.getProperty("db.embedded.fallback", "true")));
        }

        this.embeddedPort = parseIntOrDefault(
                envOrProp("QUERYFORGE_EMBEDDED_PORT", props.getProperty("db.embedded.port", "5433")), 5433);
        this.embeddedDataDir = envOrProp("QUERYFORGE_EMBEDDED_DATA_DIR",
                props.getProperty("db.embedded.dataDir", "data/pgdata"));
        this.sandboxTimeoutSeconds = parseIntOrDefault(
                props.getProperty("sandbox.timeoutSeconds", "3"), 3);
        this.sandboxMaxRows = parseIntOrDefault(
                props.getProperty("sandbox.maxRows", "500"), 500);
    }

    /**
     * Converts a standard postgres://user:pass@host:port/db?sslmode=require URI
     * into a PostgreSQL JDBC URL plus separate username/password credentials.
     */
    private ParsedPgUrl parsePostgresUri(String rawUri) {
        URI uri = URI.create(rawUri.trim());
        String host = uri.getHost();
        int port = (uri.getPort() > 0) ? uri.getPort() : 5432;
        String path = uri.getPath();
        if (path == null || path.isEmpty() || "/".equals(path)) {
            path = "/neondb";
        }
        String query = uri.getRawQuery();
        String jdbc = "jdbc:postgresql://" + host + ":" + port + path
                + ((query != null && !query.isBlank()) ? "?" + query : "?sslmode=require");

        String user = "";
        String pass = "";
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isEmpty()) {
            int colon = userInfo.indexOf(':');
            if (colon >= 0) {
                user = URLDecoder.decode(userInfo.substring(0, colon), StandardCharsets.UTF_8);
                pass = URLDecoder.decode(userInfo.substring(colon + 1), StandardCharsets.UTF_8);
            } else {
                user = URLDecoder.decode(userInfo, StandardCharsets.UTF_8);
            }
        }
        return new ParsedPgUrl(jdbc, user, pass);
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }

    private String envOrProp(String envKey, String defaultValue) {
        String envVal = System.getenv(envKey);
        return (envVal != null && !envVal.isBlank()) ? envVal.trim() : defaultValue;
    }

    private int parseIntOrDefault(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    public int getServerPort() { return serverPort; }
    public String getBindHost() { return bindHost; }
    public String getJdbcUrl() { return jdbcUrl; }
    public void setJdbcUrl(String jdbcUrl) { this.jdbcUrl = jdbcUrl; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isEmbeddedFallback() { return embeddedFallback; }
    public int getEmbeddedPort() { return embeddedPort; }
    public String getEmbeddedDataDir() { return embeddedDataDir; }
    public int getSandboxTimeoutSeconds() { return sandboxTimeoutSeconds; }
    public int getSandboxMaxRows() { return sandboxMaxRows; }

    private static class ParsedPgUrl {
        final String jdbcUrl;
        final String username;
        final String password;
        ParsedPgUrl(String jdbcUrl, String username, String password) {
            this.jdbcUrl = jdbcUrl;
            this.username = username;
            this.password = password;
        }
    }
}
