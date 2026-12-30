package io.github.osvaldojrfaria.billing.dto;

import java.math.BigDecimal;

/** What a customer owes past the due date, in US dollars, by age in days. */
public record OverdueView(
        Long customerId,
        String customerName,
        int invoices,
        BigDecimal upTo30,
        BigDecimal upTo60,
        BigDecimal upTo90,
        BigDecimal over90,
        BigDecimal lateFee,
        BigDecimal total) {}
