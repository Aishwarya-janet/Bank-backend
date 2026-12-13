package com.bank.bank_backend.dto.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccountRequest(
        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 10, message = "Currency code must be 3 to 10 characters")
        String code,

        String label,

        @NotBlank(message = "Currency symbol is required")
        @Size(max = 5, message = "Currency symbol is too long")
        String symbol
) {}