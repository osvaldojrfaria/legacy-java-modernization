package io.github.osvaldojrfaria.billing.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/** People working at the same time. The legacy application fails both: run with -Drace=true to see it. */
class RaceTest {

    private static final int PEOPLE = 20;

    @Test
    void sameTime() throws Exception {
        var target = System.getProperty("target");
        assumeTrue(target.equals("app") || Boolean.getBoolean("race"));
        try (var application = new RunningApplication(target, System.getProperty("target.java"), "UTC")) {
            var created = atTheSameTime(() -> application.send("POST", "/api/invoices", """
                    {"customerId": 1, "currency": "USD", "issueDate": "2026-11-02",
                     "lines": [{"description": "Setup", "quantity": 1, "unitPrice": 10, "taxRate": 0}]}""").statusCode());
            var paid = atTheSameTime(() -> application.send(
                    "POST", "/api/invoices/1/payments", "{\"paidOn\": \"2026-11-05\", \"amount\": 305.13}").statusCode());
            System.out.printf("%s: %d of %d invoices created, the same invoice paid %d times%n",
                    target, Collections.frequency(created, 201), PEOPLE, Collections.frequency(paid, 200));
            assertThat(created).containsOnly(201);
            assertThat(paid).containsOnlyOnce(200);
        }
    }

    private static <T> List<T> atTheSameTime(Callable<T> action) throws Exception {
        try (var people = Executors.newVirtualThreadPerTaskExecutor()) {
            return people.invokeAll(Collections.nCopies(PEOPLE, action)).stream().map(Future::resultNow).toList();
        }
    }
}
