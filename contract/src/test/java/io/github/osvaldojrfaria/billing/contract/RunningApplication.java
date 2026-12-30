package io.github.osvaldojrfaria.billing.contract;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** One of the two applications as clients meet it: a jar, a database and the exchange rate system. */
final class RunningApplication implements AutoCloseable {

    private static final Map<String, String> RATES = Map.of("EUR", "1.1", "GBP", "1.27");

    private final PostgreSQLContainer database = new PostgreSQLContainer("postgres:19-alpine");
    private final HttpServer rates = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    private final HttpClient client = HttpClient.newHttpClient();
    private final Path log;
    private final int port;
    private final Process process;

    RunningApplication(String name, String java, String timezone) throws Exception {
        database.start();
        try (var connection = DriverManager.getConnection(database.getJdbcUrl(), database.getUsername(), database.getPassword());
                var statement = connection.createStatement()) {
            statement.execute(Files.readString(Path.of("../db/schema.sql")));
            statement.execute(Files.readString(Path.of("../db/data.sql")));
        }
        rates.createContext("/rates/", exchange -> {
            var rate = RATES.get(exchange.getRequestURI().getPath().substring("/rates/".length()));
            var body = rate == null ? new byte[0] : "{\"usd\": %s}".formatted(rate).getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(rate == null ? 404 : 200, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        rates.start();
        try (var free = new ServerSocket(0)) {
            port = free.getLocalPort();
        }
        log = Path.of("target", name + ".log");
        var builder = new ProcessBuilder(java, "-Duser.timezone=" + timezone, "-jar", "../" + name + "/target/billing.jar")
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());
        builder.environment().putAll(Map.of(
                "SERVER_PORT", String.valueOf(port),
                "DB_URL", database.getJdbcUrl(),
                "DB_USER", database.getUsername(),
                "DB_PASSWORD", database.getPassword(),
                "RATES_URL", "http://localhost:" + rates.getAddress().getPort()));
        process = builder.start();
        waitUntilItAnswers();
    }

    private void waitUntilItAnswers() throws Exception {
        for (var i = 0; i < 300 && process.isAlive(); i++) {
            try {
                send("GET", "/api/customers/1", null);
                return;
            } catch (IOException _) {
                Thread.sleep(200);
            }
        }
        throw new IllegalStateException("It did not start:\n" + Files.readString(log));
    }

    HttpResponse<String> send(String method, String path, String body) throws IOException, InterruptedException {
        var publisher = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body);
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).method(method, publisher);
        if (body != null) request.header("Content-Type", "application/json");
        return client.send(request.build(), BodyHandlers.ofString());
    }

    @Override
    public void close() throws InterruptedException {
        process.destroy();
        if (!process.waitFor(20, TimeUnit.SECONDS)) process.destroyForcibly();
        rates.stop(0);
        client.close();
        database.stop();
    }
}
