package com.sportstech.api.metrics;

import com.sportstech.api.config.ConfigLoader;
import io.prometheus.client.exporter.HTTPServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Lifecycle manager for the embedded Prometheus HTTP server.
 *
 * <p>Prometheus scrapes metrics by polling {@code GET /metrics}.
 * This server binds to {@code 0.0.0.0:<port>} so both local Prometheus
 * instances and containerised scrapers (docker-compose) can reach it.
 *
 * <p>Thread-safety: start() is idempotent — safe to call from multiple
 * JUnit 5 extensions or from CI scripts that invoke multiple Surefire forks.
 */
public final class PrometheusServer {

    private static final Logger log = LoggerFactory.getLogger(PrometheusServer.class);

    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static volatile HTTPServer server;

    private static int holdSeconds = 0;

    /**
     * Starts the metrics HTTP server on {@code port} if not already running.
     * Registers a JVM shutdown hook so the server is cleanly closed after
     * the test suite finishes.
     *
     * @param port TCP port (default 9091; 9090 is typically used by Prometheus itself)
     */
    public static synchronized void start(int port) {
        if (!STARTED.compareAndSet(false, true)) {
            return;   // already started — idempotent
        }
        try {
            String holdStr = System.getProperty("prometheus.hold.seconds");
            if (holdStr == null || holdStr.trim().isEmpty()) {
                holdStr = ConfigLoader.getInstance().getProperty("prometheus.hold.seconds", "0");
            }
            if (holdStr != null) {
                try {
                    holdSeconds = Integer.parseInt(holdStr);
                } catch (NumberFormatException ignored) {}
            }

            server = new HTTPServer(new java.net.InetSocketAddress(port), MetricsRegistry.getRegistry());
            log.info("Prometheus metrics endpoint → http://localhost:{}/metrics", port);
            Runtime.getRuntime().addShutdownHook(
                    new Thread(PrometheusServer::stop, "prometheus-shutdown-hook"));
        } catch (IOException e) {
            log.warn("Could not start Prometheus HTTP server on port {}: {}", port, e.getMessage());
            STARTED.set(false);   // allow retry on a different port
        }
    }

    /** Closes the HTTP server. Called automatically by the shutdown hook. */
    public static synchronized void stop() {
        if (server != null) {
            if (holdSeconds > 0) {
                try {
                    log.info("Holding Prometheus server for {} seconds to allow scraping...", holdSeconds);
                    Thread.sleep(holdSeconds * 1000L);
                } catch (InterruptedException ignored) {}
            }
            server.close();
            server = null;
            log.info("Prometheus metrics server stopped");
        }
    }
}
