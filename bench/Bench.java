import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Start-up, memory and requests per second of both applications. Started by run.sh. */
class Bench {

    static final String JAVA8 = System.getenv().getOrDefault("JAVA8_HOME", "/usr/lib/jvm/java-8-openjdk-amd64") + "/bin/java";
    static final int PORT = 18080;
    static final int RATES_PORT = 18081;
    static final Duration WARM_UP = Duration.ofSeconds(5);
    static final Duration MEASURE = Duration.ofSeconds(10);

    static volatile int delay;

    record Variant(String name, List<String> java, String jar, Map<String, String> settings) {}

    record Result(double perSecond, long p99, int failures) {}

    static final List<Variant> VARIANTS = List.of(
            new Variant("Legacy: Java 8, Boot 2.7", List.of(JAVA8), "legacy", Map.of()),
            new Variant("Modern, platform threads", List.of("java"), "app", Map.of("SPRING_THREADS_VIRTUAL_ENABLED", "false")),
            new Variant("Modern, virtual threads", List.of("java"), "app", Map.of()));

    void main() throws Exception {
        // The other system, which takes its time to give an exchange rate.
        var rates = HttpServer.create(new InetSocketAddress("localhost", RATES_PORT), 2000);
        rates.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        rates.createContext("/", exchange -> {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException _) {
                return;
            }
            var body = "{\"usd\": 1.1}".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        rates.start();
        for (var variant : VARIANTS) {
            var starts = new ArrayList<Double>();
            for (var i = 0; i < 2; i++) {
                var process = start(variant, starts);
                stop(process);
            }
            var process = start(variant, starts);
            var idle = memory(process);
            System.out.printf("%s: start %.1f s (median of 3), %d MB after start%n", variant.name(), median(starts), idle);
            for (var scenario : new int[][] {{200, 200}, {1000, 500}}) {
                delay = scenario[0];
                var connections = scenario[1];
                load("/api/invoices/1?currency=EUR", connections, WARM_UP);
                var result = load("/api/invoices/1?currency=EUR", connections, MEASURE);
                System.out.printf("  rate takes %4d ms, %4d connections: %6.1f req/s, p99 %5d ms, %d failed, %d MB%n",
                        delay, connections, result.perSecond(), result.p99(), result.failures(), memory(process));
            }
            load("/api/reports/overdue?date=2026-11-30", 20, WARM_UP);
            var report = load("/api/reports/overdue?date=2026-11-30", 20, MEASURE);
            System.out.printf("  overdue report,       20 connections: %6.1f req/s, p99 %5d ms, %d failed%n",
                    report.perSecond(), report.p99(), report.failures());
            stop(process);
        }
        rates.stop(0);
        System.exit(0);
    }

    static Process start(Variant variant, List<Double> starts) throws Exception {
        var command = new ArrayList<>(variant.java());
        command.addAll(List.of("-Xmx512m", "-jar", variant.jar() + "/target/billing.jar"));
        var builder = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(new File("/dev/null"));
        builder.environment().putAll(variant.settings());
        builder.environment().putAll(Map.of(
                "SERVER_PORT", "" + PORT, "DB_URL", System.getenv("DB_URL"), "RATES_URL", "http://localhost:" + RATES_PORT));
        var begin = System.nanoTime();
        var process = builder.start();
        try (var client = HttpClient.newHttpClient()) {
            while (process.isAlive()) {
                try {
                    client.send(get("/api/customers/1"), BodyHandlers.discarding());
                    starts.add((System.nanoTime() - begin) / 1e9);
                    return process;
                } catch (java.io.IOException _) {
                    Thread.sleep(20);
                }
            }
        }
        throw new IllegalStateException(variant.name() + " did not start");
    }

    static void stop(Process process) throws Exception {
        process.destroy();
        if (!process.waitFor(35, TimeUnit.SECONDS)) process.destroyForcibly().waitFor();
    }

    /** Every connection sends its next request as soon as it has the answer. */
    static Result load(String path, int connections, Duration time) throws Exception {
        var times = new ConcurrentLinkedQueue<Long>();
        var failures = new AtomicInteger();
        var end = System.nanoTime() + time.toNanos();
        try (var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
                var people = Executors.newVirtualThreadPerTaskExecutor()) {
            for (var i = 0; i < connections; i++) {
                people.submit(() -> {
                    while (System.nanoTime() < end) {
                        var begin = System.nanoTime();
                        try {
                            var status = client.send(get(path), BodyHandlers.discarding()).statusCode();
                            if (status != 200) failures.incrementAndGet();
                            else if (System.nanoTime() < end) times.add((System.nanoTime() - begin) / 1_000_000);
                        } catch (java.io.IOException _) {
                            failures.incrementAndGet();
                        }
                    }
                    return null;
                });
            }
        }
        var sorted = times.stream().mapToLong(Long::longValue).sorted().toArray();
        var p99 = sorted.length == 0 ? -1 : sorted[(int) (sorted.length * 0.99)];
        return new Result(sorted.length / (time.toMillis() / 1000.0), p99, failures.get());
    }

    static HttpRequest get(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + PORT + path)).timeout(Duration.ofSeconds(60)).build();
    }

    static long memory(Process process) throws Exception {
        return Files.readAllLines(Path.of("/proc/" + process.pid() + "/status")).stream()
                .filter(line -> line.startsWith("VmRSS"))
                .mapToLong(line -> Long.parseLong(line.replaceAll("\\D", "")) / 1024)
                .findFirst()
                .orElseThrow();
    }

    static double median(List<Double> values) {
        var sorted = values.stream().mapToDouble(Double::doubleValue).toArray();
        Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }
}
