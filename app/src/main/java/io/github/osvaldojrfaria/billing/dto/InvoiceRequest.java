package io.github.osvaldojrfaria.billing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** @param dueDate 30 days after the issue date when it is missing */
public record InvoiceRequest(
        @NotNull Long customerId,
        @NotNull String currency,
        @NotNull LocalDate issueDate,
        LocalDate dueDate,
        @NotEmpty List<@Valid @NotNull Line> lines) {

    public record Line(
            @NotBlank String description, @NotNull @Min(1) Integer quantity, @NotNull BigDecimal unitPrice, @NotNull BigDecimal taxRate) {}
}
