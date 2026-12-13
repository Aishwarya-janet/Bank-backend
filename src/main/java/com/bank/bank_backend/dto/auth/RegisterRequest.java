package com.bank.bank_backend.dto.auth;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{4,30}$",
                message = "Username must be 4-30 letters, digits or underscores")
        String username,

        @NotBlank @Email(message = "Enter a valid email address") @Size(max = 100)
        String email,

        @NotBlank @Pattern(regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$",
                message = "Password needs 8-64 characters with upper, lower, digit and symbol")
        String password,

        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,

        @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
        String phone,

        @NotNull @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,

        @NotBlank @Pattern(regexp = "^(MALE|FEMALE|OTHER)$", message = "Gender must be MALE, FEMALE or OTHER")
        String gender,

        @NotBlank @Size(max = 255) String address,
        @NotBlank @Size(max = 50) String city,

        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Pincode must be 6 digits")
        String pincode,

        @NotBlank @Pattern(regexp = "^[A-Za-z]{5}\\d{4}[A-Za-z]$", message = "PAN must look like ABCDE1234F")
        String panNumber,

        @NotNull @DecimalMin(value = "0.0", message = "Income cannot be negative") BigDecimal monthlyIncome,

        @NotNull @Positive Long branchId
) {}