package io.github.osvaldojrfaria.billing.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.osvaldojrfaria.billing.model.Customer;
import io.github.osvaldojrfaria.billing.model.Invoice;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OverdueTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    private static Invoice due(int daysAgo) {
        var customer = new Customer("Acorn Tools", "accounts@acorn.example", "US");
        var due = TODAY.minusDays(daysAgo);
        var invoice = new Invoice("INV-1", customer, "USD", BigDecimal.ONE, due.minusDays(30), due);
        invoice.add("Setup", 1, new BigDecimal(daysAgo), BigDecimal.ZERO);
        return invoice;
    }

    @Test
    void sortsByAgeWithTheLimitsInTheYoungerColumn() {
        var view = Stream.of(30, 31, 60, 61, 90, 91).map(OverdueTest::due).collect(Overdue.on(TODAY));
        assertThat(view.invoices()).isEqualTo(6);
        assertThat(view.upTo30()).isEqualByComparingTo("30");
        assertThat(view.upTo60()).isEqualByComparingTo("91");
        assertThat(view.upTo90()).isEqualByComparingTo("151");
        assertThat(view.over90()).isEqualByComparingTo("91");
        assertThat(view.total()).isEqualByComparingTo(view.lateFee().add(new BigDecimal("363")));
    }

    @ParameterizedTest
    @CsvSource({"100, 30, 3.00", "100, 15, 2.50", "0.50, 90, 0.03", "0, 90, 0.00"})
    void lateFeeGrowsByTheDay(BigDecimal balance, long days, BigDecimal fee) {
        assertThat(Overdue.lateFee(balance, days)).isEqualTo(fee);
    }
}
