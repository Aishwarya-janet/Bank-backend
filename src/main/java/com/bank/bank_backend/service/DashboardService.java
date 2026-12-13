package com.bank.bank_backend.service;

import com.bank.bank_backend.entity.Account;
import com.bank.bank_backend.entity.Card;
import com.bank.bank_backend.entity.Transaction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final AccountService accountService;
    private final CardService cardService;
    private final TransactionService transactionService;

    public DashboardService(AccountService accountService,
                            CardService cardService,
                            TransactionService transactionService) {
        this.accountService = accountService;
        this.cardService = cardService;
        this.transactionService = transactionService;
    }

    public Map<String, Object> getDashboard(Long userId) {
        List<Account> accounts = accountService.getUserAccounts(userId);
        List<Card> cards = cardService.getUserCards(userId);
        List<Transaction> transactions = transactionService.getUserTransactions(userId, 0, 20);

        BigDecimal totalAccountBalance = accounts.stream()
                .map(acc -> acc.getBalance() != null ? acc.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalCardBalance = cards.stream()
                .map(card -> card.getBalance() != null ? card.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalAccountBalance", totalAccountBalance);
        data.put("totalCardBalance", totalCardBalance);
        data.put("accountCount", accounts.size());
        data.put("cardCount", cards.size());
        data.put("accounts", accounts);
        data.put("cards", cards);
        data.put("transactions", transactions);

        return data;
    }
}
