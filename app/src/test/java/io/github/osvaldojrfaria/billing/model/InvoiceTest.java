package io.github.osvaldojrfaria.billing.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InvoiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 2);

    private static Invoice invoice(String price, String taxRate, String exchangeRate) {
        var customer = new Customer("Acorn Tools", "accounts@acorn.example", "US");
        var invoice = new Invoice("INV-1", customer, "EUR", new BigDecimal(exchangeRate), DAY, DAY.plusDays(30));
        invoice.add("Setup", 1, new BigDecimal(price), new BigDecimal(taxRate));
        return invoice;
    }

    private static void pay(Invoice invoice, String amount) {
        invoice.pay(DAY, new BigDecimal(amount));
    }

    @ParameterizedTest
    @CsvSource({"14.00, 7.25, 1.02", "2.90, 5, 0.15", "100, 0, 0.00"})
    void halfACentOfTaxGoesUp(String price, String rate, String tax) {
        assertThat(invoice(price, rate, "1").getTax()).isEqualByComparingTo(tax);
    }

    @Test
    void addsUpAndConverts() {
        var invoice = invoice("91.00", "20", "1.1");
        assertThat(invoice.getTotal()).isEqualByComparingTo("109.20");
        assertThat(invoice.getTotalUsd()).isEqualByComparingTo("120.12");
    }

    @Test
    void paidInDimesIsPaid() {
        var invoice = invoice("164.32", "0", "1");
        pay(invoice, "0.10");
        pay(invoice, "0.20");
        assertThat(invoice.getStatus()).isEqualTo(Invoice.Status.OPEN);
        pay(invoice, "164.02");
        assertThat(invoice.balance()).isZero();
        assertThat(invoice.getStatus()).isEqualTo(Invoice.Status.PAID);
        assertThatThrownBy(() -> pay(invoice, "1")).hasMessage("Invoice is PAID");
    }

    @ParameterizedTest
    @CsvSource({"0", "-1", "0.004", "10.01"})
    void refusesAmounts(String amount) {
        var invoice = invoice("10", "0", "1");
        assertThatThrownBy(() -> pay(invoice, amount)).hasMessage("Amount must be between 0.01 and 10.00");
    }

    @Test
    void cancelsOnlyWhatNobodyPaid() {
        var invoice = invoice("10", "0", "1");
        pay(invoice, "1");
        assertThatThrownBy(invoice::cancel).hasMessage("Invoice has payments");
        var other = invoice("10", "0", "1");
        other.cancel();
        assertThatThrownBy(other::cancel).hasMessage("Invoice is CANCELLED");
    }
}
