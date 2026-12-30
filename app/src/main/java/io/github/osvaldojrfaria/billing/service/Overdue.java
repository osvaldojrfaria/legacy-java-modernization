package io.github.osvaldojrfaria.billing.service;

import io.github.osvaldojrfaria.billing.dto.OverdueView;
import io.github.osvaldojrfaria.billing.model.Invoice;
import io.github.osvaldojrfaria.billing.model.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collector;

/** Adds up the overdue invoices of one customer: by age, with a late fee of 2% plus 1% a month. */
final class Overdue {

    private final LocalDate date;
    private Long customerId;
    private String customerName;
    private int invoices;
    private BigDecimal upTo30 = BigDecimal.ZERO;
    private BigDecimal upTo60 = BigDecimal.ZERO;
    private BigDecimal upTo90 = BigDecimal.ZERO;
    private BigDecimal over90 = BigDecimal.ZERO;
    private BigDecimal lateFee = BigDecimal.ZERO;

    private Overdue(LocalDate date) {
        this.date = date;
    }

    static Collector<Invoice, ?, OverdueView> on(LocalDate date) {
        return Collector.of(() -> new Overdue(date), Overdue::add, Overdue::noMerge, Overdue::view);
    }

    private void add(Invoice invoice) {
        customerId = invoice.getCustomer().getId();
        customerName = invoice.getCustomer().getName();
        invoices++;
        var days = ChronoUnit.DAYS.between(invoice.getDueDate(), date);
        var balance = Money.round(invoice.balance().multiply(invoice.getExchangeRate()));
        if (days <= 30) upTo30 = upTo30.add(balance);
        else if (days <= 60) upTo60 = upTo60.add(balance);
        else if (days <= 90) upTo90 = upTo90.add(balance);
        else over90 = over90.add(balance);
        lateFee = lateFee.add(lateFee(balance, days));
    }

    /** balance * (2% + 1% * days / 30), with the only division at the end. */
    static BigDecimal lateFee(BigDecimal balance, long days) {
        return Money.divide(balance.multiply(BigDecimal.valueOf(60 + days)), BigDecimal.valueOf(3000));
    }

    private OverdueView view() {
        return new OverdueView(
                customerId,
                customerName,
                invoices,
                upTo30,
                upTo60,
                upTo90,
                over90,
                lateFee,
                upTo30.add(upTo60).add(upTo90).add(over90).add(lateFee));
    }

    private Overdue noMerge(Overdue other) {
        throw new UnsupportedOperationException("Not for parallel streams");
    }
}
