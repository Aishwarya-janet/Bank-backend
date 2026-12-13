package com.bank.bank_backend.dto.transaction;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ConvertRequest(
        @NotBlank(message = "Source currency is required")
        String fromCurrency,

        @NotBlank(message = "Target currency is required")
        String toCurrency,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        BigDecimal amount
) {}