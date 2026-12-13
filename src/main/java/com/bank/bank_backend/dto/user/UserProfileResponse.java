package com.bank.bank_backend.dto.user;

/** Customer fields are null for staff, employee fields are null for customers. */
public record UserProfileResponse(
        Long userId,
        String username,
        String email,
        String role,
        String status,
        Long customerId,
        String fullName,
        String phone,
        String branchName,
        String kycStatus,
        Long employeeId,
        String designation
) {}