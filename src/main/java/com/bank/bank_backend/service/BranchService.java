package com.bank.bank_backend.service;

import com.bank.bank_backend.dto.common.BranchResponse;
import com.bank.bank_backend.repository.BranchRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    public List<BranchResponse> listAll() {
        return branchRepository.findAll(Sort.by("branchName")).stream()
                .map(b -> new BranchResponse(b.getId(), b.getBranchCode(), b.getBranchName(), b.getCity(), b.getState()))
                .toList();
    }
}