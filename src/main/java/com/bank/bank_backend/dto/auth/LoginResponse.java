package com.bank.bank_backend.dto.auth;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        Long userId,
        String username,
        String role,
        Long customerId,
        Long employeeId,
        String displayName
) {}