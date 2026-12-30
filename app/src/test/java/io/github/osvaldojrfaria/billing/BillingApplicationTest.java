package io.github.osvaldojrfaria.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import com.zaxxer.hikari.HikariDataSource;
import io.github.osvaldojrfaria.billing.service.InvoiceService;
import io.github.osvaldojrfaria.billing.service.RatesUnavailableException;
import jakarta.persistence.EntityManagerFactory;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/** What the contract cannot see from outside: queries, connections and time limits. */
@SpringBootTest(properties = {
    "spring.jpa.properties.hibernate.generate_statistics=true", "spring.http.clients.read-timeout=300ms"
})
class BillingApplicationTest {

    @ServiceConnection
    static final PostgreSQLContainer DATABASE = new PostgreSQLContainer("postgres:19-alpine")
            .withCopyFileToContainer(MountableFile.forHostPath("../db/schema.sql"), "/docker-entrypoint-initdb.d/1.sql")
            .withCopyFileToContainer(MountableFile.forHostPath("../db/data.sql"), "/docker-entrypoint-initdb.d/2.sql");

    static {
        DATABASE.start();
    }

    private static final HttpServer RATES = rates();
    private static final AtomicInteger CONNECTIONS_DURING_THE_CALL = new AtomicInteger(-1);
    private static HikariDataSource pool;

    @Autowired
    private InvoiceService invoices;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    void pool(HikariDataSource dataSource) {
        pool = dataSource;
    }

    private static HttpServer rates() {
        try {
            var server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/rates/EUR", exchange -> {
                CONNECTIONS_DURING_THE_CALL.set(pool.getHikariPoolMXBean().getActiveConnections());
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, 0);
                exchange.getResponseBody().write("{\"usd\": 1.1}".getBytes());
                exchange.close();
            });
            // Never answers.
            server.createContext("/rates/SLOW", _ -> {});
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void ratesUrl(DynamicPropertyRegistry registry) {
        registry.add("rates.url", () -> "http://localhost:" + RATES.getAddress().getPort());
    }

    @AfterAll
    static void stopRates() {
        RATES.stop(0);
    }

    @Test
    void theReportIsOneQuery() {
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        assertThat(invoices.overdue(LocalDate.of(2026, 11, 30))).hasSize(10);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void waitingForTheRateHoldsNoConnection() {
        assertThat(invoices.findIn(1L, "EUR").total()).isEqualByComparingTo("277.39");
        assertThat(CONNECTIONS_DURING_THE_CALL).hasValue(0);
    }

    @Test
    void aSlowRateSystemIsGivenUpOn() {
        assertThatThrownBy(() -> invoices.findIn(1L, "SLOW")).isInstanceOf(RatesUnavailableException.class);
    }
}
