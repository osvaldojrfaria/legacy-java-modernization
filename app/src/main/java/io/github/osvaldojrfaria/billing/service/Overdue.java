package io.github.osvaldojrfaria.billing.service;

import io.github.osvaldojrfaria.billing.dto.OverdueView;
import io.github.osvaldojrfaria.billing.model.Invoice;
import io.github.osvaldojrfaria.billing.model.Money;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collector;

/** Adds up the overdue invoices of one customer: by age, with a late fee of 2% plus 1% a month. */
final class Overdue {

    private final LocalDate date;
    private Long customerId;
    private String customerName;
    private int invoices;
    private double upTo30;
    private double upTo60;
    private double upTo90;
    private double over90;
    private double lateFee;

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
        var balance = Money.round(invoice.balance() * invoice.getExchangeRate());
        if (days <= 30) upTo30 += balance;
        else if (days <= 60) upTo60 += balance;
        else if (days <= 90) upTo90 += balance;
        else over90 += balance;
        lateFee += lateFee(balance, days);
    }

    static double lateFee(double balance, long days) {
        return Money.round(balance * 0.02 + balance * 0.01 * days / 30);
    }

    private OverdueView view() {
        return new OverdueView(
                customerId,
                customerName,
                invoices,
                Money.round(upTo30),
                Money.round(upTo60),
                Money.round(upTo90),
                Money.round(over90),
                Money.round(lateFee),
                Money.round(upTo30 + upTo60 + upTo90 + over90 + lateFee));
    }

    private Overdue noMerge(Overdue other) {
        throw new UnsupportedOperationException("Not for parallel streams");
    }
}
