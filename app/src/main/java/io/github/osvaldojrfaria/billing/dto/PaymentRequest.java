package io.github.osvaldojrfaria.billing.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(@NotNull LocalDate paidOn, @NotNull BigDecimal amount) {}
