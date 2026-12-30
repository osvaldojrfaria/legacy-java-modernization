package io.github.osvaldojrfaria.billing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank String name, @NotBlank String email, @NotBlank @Size(min = 2, max = 2) String country) {}
