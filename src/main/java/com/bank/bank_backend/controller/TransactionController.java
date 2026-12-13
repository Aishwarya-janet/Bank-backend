package com.bank.bank_backend.controller;

import com.bank.bank_backend.entity.Transaction;
import com.bank.bank_backend.security.CustomUserDetails;
import com.bank.bank_backend.service.TransactionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public List<Transaction> getUserTransactions(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return transactionService.getUserTransactions(user.getUserId(), page, size);
    }

    @GetMapping("/account/{accountId}")
    public List<Transaction> getTransactionsByAccount(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return transactionService.getTransactionsByAccount(accountId, user.getUserId(), page, size);
    }

    @GetMapping("/card/{cardId}")
    public List<Transaction> getTransactionsByCard(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long cardId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return transactionService.getTransactionsByCard(cardId, user.getUserId(), page, size);
    }
}