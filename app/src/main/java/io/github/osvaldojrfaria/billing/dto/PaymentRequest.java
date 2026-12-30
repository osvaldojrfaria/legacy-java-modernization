package io.github.osvaldojrfaria.billing.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record PaymentRequest(@NotNull LocalDate paidOn, @NotNull Double amount) {}
