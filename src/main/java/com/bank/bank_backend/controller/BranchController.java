package com.bank.bank_backend.controller;

import com.bank.bank_backend.dto.common.BranchResponse;
import com.bank.bank_backend.service.BranchService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/branches")
@Tag(name = "Branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    /** Public: the registration form needs it before anyone is logged in. */
    @GetMapping
    public List<BranchResponse> list() {
        return branchService.listAll();
    }
}