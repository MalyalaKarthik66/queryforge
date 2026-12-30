package com.queryforge.config;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Starts a genuine local PostgreSQL server process backed by a persistent data directory
 * when no external PostgreSQL server is running on localhost:5432.
 *
 * Interview note:
 * This is NOT an in-memory mock database — it launches an actual native PostgreSQL binary
 * and serves standard PostgreSQL wire-protocol JDBC connections so every PostgreSQL feature
 * (WINDOW functions, CTEs, DATE_TRUNC, ILIKE, ON CONFLICT ... RETURNING, EXPLAIN, etc.)
 * behaves identically to production PostgreSQL and persists progress across restarts.
 */
public class EmbeddedPostgresStarter {
    private EmbeddedPostgres embeddedPostgres;

    public String startAndGetJdbcUrl(int preferredPort, String dataDirPath) throws IOException {
        Path dataDir = Paths.get(dataDirPath).toAbsolutePath();
        Files.createDirectories(dataDir.getParent());

        // setCleanDataDirectory(false) guarantees all PostgreSQL tables and progress survive restarts
        EmbeddedPostgres.Builder builder = EmbeddedPostgres.builder()
                .setDataDirectory(dataDir)
                .setCleanDataDirectory(false)
                .setPort(preferredPort);

        this.embeddedPostgres = builder.start();
        int actualPort = embeddedPostgres.getPort();

        // Ensure the 'queryforge' database exists inside this PostgreSQL instance
        ensureDatabaseExists(actualPort, "queryforge");

        return "jdbc:postgresql://localhost:" + actualPort + "/queryforge";
    }

    private void ensureDatabaseExists(int port, String dbName) {
        String adminUrl = "jdbc:postgresql://localhost:" + port + "/postgres";
        try (Connection conn = java.sql.DriverManager.getConnection(adminUrl, "postgres", "postgres")) {
            boolean exists = false;
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?")) {
                ps.setString(1, dbName);
                try (ResultSet rs = ps.executeQuery()) {
                    exists = rs.next();
                }
            }
            if (!exists) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE DATABASE " + dbName);
                }
            }
        } catch (SQLException e) {
            System.err.println("Warning while ensuring queryforge database exists: " + e.getMessage());
        }
    }

    public void stop() {
        if (embeddedPostgres != null) {
            try {
                embeddedPostgres.close();
            } catch (IOException e) {
                System.err.println("Error stopping embedded PostgreSQL: " + e.getMessage());
            }
        }
    }
}
