package com.bank.bank_backend.dto.common;

import com.bank.bank_backend.entity.Branch;

public record BranchResponse(Long id, String code, String name, String city, String state) {

    public static BranchResponse fromEntity(Branch branch) {
        return new BranchResponse(
                branch.getId(),
                branch.getBranchCode(),
                branch.getBranchName(),
                branch.getCity(),
                branch.getState()
        );
    }
}