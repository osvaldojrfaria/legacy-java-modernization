package io.github.osvaldojrfaria.billing.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Sends the same requests to the legacy application or to the modern one, and expects the answers that
 * the legacy one gave. {@code intended/} holds the few that changed on purpose: see docs/intended-changes.md.
 */
class ContractTest {

    private static final String TARGET = System.getProperty("target");
    private static final boolean UPDATE = Boolean.getBoolean("golden.update");
    private static final JsonMapper JSON =
            JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    private static RunningApplication application;

    record Case(String name, String method, String path, String body) {

        static Case parse(String line) {
            var parts = line.split("\\s*\\|\\s*", 3);
            var request = parts[1].strip().split(" ");
            return new Case(parts[0], request[0], request[1], parts.length > 2 ? parts[2] : null);
        }

        @Override
        public String toString() {
            return name;
        }
    }

    static List<Case> cases() throws Exception {
        return Files.readAllLines(Path.of("cases.txt")).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(Case::parse)
                .toList();
    }

    @BeforeAll
    static void start() throws Exception {
        application = new RunningApplication(
                TARGET, System.getProperty("target.java"), System.getProperty("target.timezone"));
    }

    @AfterAll
    static void stop() throws Exception {
        if (application != null) application.close();
    }

    @ParameterizedTest
    @MethodSource("cases")
    void answersAsBefore(Case request) throws Exception {
        var response = application.send(request.method(), request.path(), request.body());
        var answer = JSON.createObjectNode();
        answer.put("status", response.statusCode());
        answer.put("type", response.headers().firstValue("Content-Type").orElse(""));
        answer.set("body", stable(response));

        var golden = Path.of("golden", request.name() + ".json");
        var intended = Path.of("intended", request.name() + ".json");
        var expected = TARGET.equals("app") && Files.exists(intended) ? intended : golden;
        if (UPDATE) {
            // Only the legacy application defines the contract; the modern one can only add an intended change.
            var file = TARGET.equals("legacy") ? golden : intended;
            if (file == intended && same(answer, JSON.readTree(golden))) Files.deleteIfExists(intended);
            else Files.writeString(file, JSON.writeValueAsString(answer) + "\n");
            return;
        }
        var want = JSON.readTree(expected);
        assertThat(same(answer, want))
                .withFailMessage(() -> "%s: expected %s%nbut got %s".formatted(expected, want, answer))
                .isTrue();
    }

    /** An error may say more than it did, or have a better status. What clients read is still there. */
    @ParameterizedTest
    @MethodSource("cases")
    void errorsOnlyGainFields(Case request) throws Exception {
        var file = Path.of("intended", request.name() + ".json");
        assumeTrue(Files.exists(file));
        var before = JSON.readTree(Path.of("golden", request.name() + ".json"));
        var after = JSON.readTree(file);
        if (before.path("status").asInt() < 400 || after.path("status").asInt() < 400) return;
        assertThat(after.path("body").propertyNames()).containsAll(before.path("body").propertyNames());
        if (before.path("status").equals(after.path("status")))
            before.path("body").properties().forEach(field ->
                    assertThat(after.path("body").path(field.getKey())).isEqualTo(field.getValue()));
    }

    /** Numbers by value: 10.0 and 10.00 are the same to whoever reads JSON. */
    private static boolean same(JsonNode a, JsonNode b) {
        return a.equals(
                (x, y) -> x.isNumber() && y.isNumber() ? x.decimalValue().compareTo(y.decimalValue()) : x.equals(y) ? 0 : 1, b);
    }

    /** Leaves out what no client can rely on: the time, and the wording of an unexpected failure. */
    private static JsonNode stable(HttpResponse<String> response) {
        if (response.body().isEmpty()) return JSON.nullNode();
        var json = JSON.readTree(response.body());
        if (json instanceof ObjectNode object) {
            if (object.has("timestamp")) object.put("timestamp", "<now>");
            if (response.statusCode() == 500 && object.has("message")) object.put("message", "<internals>");
        }
        return json;
    }
}
