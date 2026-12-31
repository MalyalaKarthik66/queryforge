package com.queryforge;

import com.queryforge.config.DatabaseConfig;
import com.queryforge.config.DatabaseConnectionManager;
import com.queryforge.config.SchemaInitializer;
import com.queryforge.dao.JdbcProgressDao;
import com.queryforge.dao.JdbcSubmissionDao;
import com.queryforge.dao.ProgressRepository;
import com.queryforge.dao.SubmissionRepository;
import com.queryforge.service.ContentLoaderService;
import com.queryforge.service.SqlSandboxService;
import com.queryforge.service.TimetableService;
import com.queryforge.web.ContestApiHandler;
import com.queryforge.web.CourseApiHandler;
import com.queryforge.web.PlaygroundApiHandler;
import com.queryforge.web.ProblemApiHandler;
import com.queryforge.web.ProgressApiHandler;
import com.queryforge.web.StaticFileHandler;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry point for QueryForge — Core Java + PostgreSQL SQL Interview Preparation Platform.
 *
 * Architecture overview (easy to walk through in a placement interview):
 * 1. DatabaseConnectionManager establishes JDBC connectivity to PostgreSQL.
 * 2. SchemaInitializer verifies persistent tables in schema 'qf_app'.
 * 3. ContentLoaderService loads verbatim markdown chapters, 287 SQL problems, and 14 contests.
 * 4. Built-in Java HttpServer + fixed thread pool (multithreading) routes REST APIs & static UI.
 * 5. Shutdown hook gracefully stops HTTP traffic and flushes PostgreSQL on exit.
 */
public class Main {
    public static void main(String[] args) {
        DatabaseConfig config = new DatabaseConfig();
        DatabaseConnectionManager connectionManager = new DatabaseConnectionManager(config);

        try {
            System.out.println("===================================================");
            System.out.println("  QueryForge | Master SQL. Crack the Interview.");
            System.out.println("===================================================");

            // 1. Connect to PostgreSQL (external or persistent local fallback)
            connectionManager.initialize();

            // 2. Ensure persistent application tables exist in PostgreSQL (qf_app schema)
            SchemaInitializer schemaInitializer = new SchemaInitializer(connectionManager);
            schemaInitializer.initializeSchema();

            // 3. Load verbatim ChatGPT chapters, SQL problem banks, and timed contests
            ContentLoaderService contentLoader = new ContentLoaderService();
            contentLoader.loadAllContent();

            // 4. Wire DAOs and Services using clean constructor injection (no frameworks!)
            ProgressRepository progressDao = new JdbcProgressDao(connectionManager);
            SubmissionRepository submissionDao = new JdbcSubmissionDao(connectionManager);
            SqlSandboxService sandboxService = new SqlSandboxService(connectionManager);
            TimetableService timetableService = new TimetableService();

            // 5. Create Core Java HttpServer with a multithreaded ExecutorService
            int port = config.getServerPort();
            String bindHost = config.getBindHost();
            HttpServer server = HttpServer.create(new InetSocketAddress(bindHost, port), 0);
            ExecutorService threadPool = Executors.newFixedThreadPool(8);
            server.setExecutor(threadPool);

            // Register REST API route handlers
            CourseApiHandler courseHandler = new CourseApiHandler(contentLoader, progressDao);
            ProblemApiHandler problemHandler = new ProblemApiHandler(
                    contentLoader, sandboxService, progressDao, submissionDao);
            ContestApiHandler contestHandler = new ContestApiHandler(contentLoader, progressDao);
            ProgressApiHandler progressHandler = new ProgressApiHandler(
                    contentLoader, progressDao, submissionDao, timetableService);
            PlaygroundApiHandler playgroundHandler = new PlaygroundApiHandler(sandboxService);

            server.createContext("/api/health", exchange -> {
                byte[] ok = "{\"status\":\"ok\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(200, ok.length);
                try (var os = exchange.getResponseBody()) { os.write(ok); }
                exchange.close();
            });
            server.createContext("/api/syllabus", courseHandler);
            server.createContext("/api/chapters", courseHandler);
            server.createContext("/api/sections", courseHandler);
            server.createContext("/api/problems", problemHandler);
            server.createContext("/api/contests", contestHandler);
            server.createContext("/api/progress", progressHandler);
            server.createContext("/api/timetable", progressHandler);
            server.createContext("/api/submissions", progressHandler);
            server.createContext("/api/playground", playgroundHandler);

            // Serve HTML/CSS/Vanilla JS frontend
            server.createContext("/", new StaticFileHandler());

            // Register graceful shutdown hook so Ctrl+C or stop.ps1 preserves all PostgreSQL data
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n[QueryForge] Shutting down cleanly...");
                server.stop(1);
                threadPool.shutdown();
                connectionManager.shutdown();
                System.out.println("[QueryForge] Goodbye! Your progress is safely saved in PostgreSQL.");
            }));

            server.start();
            System.out.println("[HTTP] QueryForge is running at http://localhost:" + port);
            System.out.println("[INFO] Press Ctrl+C (or run .\\stop.ps1) to stop safely.");

        } catch (Exception e) {
            System.err.println("[FATAL] Failed to start QueryForge: " + e.getMessage());
            e.printStackTrace();
            connectionManager.shutdown();
            System.exit(1);
        }
    }
}
