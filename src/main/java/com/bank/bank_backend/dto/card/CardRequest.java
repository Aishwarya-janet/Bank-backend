package com.bank.bank_backend.dto.card;

import java.math.BigDecimal;

public record CardRequest(
        Long accountNumber,
        String cardNumber,
        String pin,
        BigDecimal amount,
        String billingAddress
) {}
