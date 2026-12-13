package com.bank.bank_backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        long resetTokenMinutes,
        String frontendUrl,
        String mailFrom
) {
    public record Jwt(String secret, long expirationMinutes) {}
}