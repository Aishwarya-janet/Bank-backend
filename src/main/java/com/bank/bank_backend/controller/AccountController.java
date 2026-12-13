package com.bank.bank_backend.controller;

import com.bank.bank_backend.dto.account.AccountRequest;
import com.bank.bank_backend.dto.transaction.ConvertRequest;
import com.bank.bank_backend.dto.transaction.TransferRequest;
import com.bank.bank_backend.entity.Account;
import com.bank.bank_backend.entity.Transaction;
import com.bank.bank_backend.security.CustomUserDetails;
import com.bank.bank_backend.service.AccountService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Account createAccount(@AuthenticationPrincipal CustomUserDetails user,
                                 @Valid @RequestBody AccountRequest request) {
        return accountService.createAccount(user.getUserId(), request);
    }

    @GetMapping
    public List<Account> getUserAccounts(@AuthenticationPrincipal CustomUserDetails user) {
        return accountService.getUserAccounts(user.getUserId());
    }

    @GetMapping("/{accountNumber}")
    public Account getAccountByNumber(@PathVariable Long accountNumber) {
        return accountService.getAccountByNumber(accountNumber);
    }

    @PostMapping("/transfer")
    public Transaction transferFunds(@AuthenticationPrincipal CustomUserDetails user,
                                     @Valid @RequestBody TransferRequest request) {
        return accountService.transferFunds(user.getUserId(), request);
    }

    @PostMapping("/convert")
    public Transaction convertCurrency(@AuthenticationPrincipal CustomUserDetails user,
                                       @Valid @RequestBody ConvertRequest request) {
        return accountService.convertCurrency(user.getUserId(), request);
    }
}