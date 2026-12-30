package io.github.osvaldojrfaria.billing.dto;

/** What a customer owes past the due date, in US dollars, by age in days. */
public record OverdueView(
        Long customerId,
        String customerName,
        int invoices,
        Double upTo30,
        Double upTo60,
        Double upTo90,
        Double over90,
        Double lateFee,
        Double total) {}
