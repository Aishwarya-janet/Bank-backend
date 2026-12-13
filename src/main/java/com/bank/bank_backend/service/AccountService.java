package com.bank.bank_backend.service;

import com.bank.bank_backend.dto.account.AccountRequest;
import com.bank.bank_backend.dto.transaction.ConvertRequest;
import com.bank.bank_backend.dto.transaction.TransferRequest;
import com.bank.bank_backend.entity.Account;
import com.bank.bank_backend.entity.Transaction;
import com.bank.bank_backend.entity.TransactionType;
import com.bank.bank_backend.entity.User;
import com.bank.bank_backend.repository.AccountRepository;
import com.bank.bank_backend.repository.CustomerRepository;
import com.bank.bank_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional
public class AccountService {

    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");
    private static final BigDecimal FEE_RATE = new BigDecimal("0.01");
    private static final BigDecimal TOTAL_MULTIPLIER = new BigDecimal("1.01");

    private static final Map<String, String> CURRENCIES = Map.of(
            "USD", "United States Dollar",
            "EUR", "Euro",
            "GBP", "British Pound",
            "JPY", "Japanese Yen",
            "INR", "Indian Rupee"
    );

    // Sample rates relative to USD for local conversion testing
    private static final Map<String, BigDecimal> RATES_FROM_USD = Map.of(
            "USD", new BigDecimal("1.0000"),
            "EUR", new BigDecimal("0.9200"),
            "GBP", new BigDecimal("0.7900"),
            "JPY", new BigDecimal("155.0000"),
            "INR", new BigDecimal("84.5000")
    );

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final TransactionService transactionService;

    public AccountService(AccountRepository accountRepository,
                          UserRepository userRepository,
                          CustomerRepository customerRepository,
                          TransactionService transactionService) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.transactionService = transactionService;
    }

    public Account createAccount(Long userId, AccountRequest request) {
        String code = request.code().trim().toUpperCase();

        if (accountRepository.existsByOwner_IdAndCurrencyCodeIgnoreCase(userId, code)) {
            throw new IllegalArgumentException("Account already exists for currency: " + code);
        }

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        String accountName = customerRepository.findByUser_Id(userId)
                .map(c -> (c.getFirstName() + " " + c.getLastName()).trim())
                .orElse(owner.getUsername());

        String label = (request.label() != null && !request.label().isBlank())
                ? request.label().trim()
                : CURRENCIES.getOrDefault(code, code + " Account");

        Long accountNumber;
        do {
            accountNumber = ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L);
        } while (accountRepository.existsByAccountNumber(accountNumber));

        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setAccountName(accountName);
        account.setCurrencyCode(code);
        account.setCurrencyLabel(label);
        account.setCurrencySymbol(request.symbol().trim());
        account.setBalance(INITIAL_BALANCE);
        account.setOwner(owner);

        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public List<Account> getUserAccounts(Long userId) {
        return accountRepository.findAllByOwner_Id(userId);
    }

    @Transactional(readOnly = true)
    public Account getAccountByNumber(Long accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountNumber));
    }

    public Transaction transferFunds(Long userId, TransferRequest request) {
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be greater than zero");
        }

        String code = request.code().trim().toUpperCase();
        BigDecimal fee = amount.multiply(FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDebit = amount.multiply(TOTAL_MULTIPLIER).setScale(2, RoundingMode.HALF_UP);

        List<Account> userAccounts = accountRepository.findAllByOwner_Id(userId);
        Account sender = userAccounts.stream()
                .filter(acc -> code.equalsIgnoreCase(acc.getCurrencyCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Sender account not found for currency: " + code));

        Account receiver = accountRepository.findByAccountNumber(request.recipientAccountNumber())
                .orElseThrow(() -> new IllegalArgumentException("Receiver account not found: " + request.recipientAccountNumber()));

        if (sender.getId().equals(receiver.getId())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        if (sender.getBalance().compareTo(totalDebit) < 0) {
            throw new IllegalArgumentException("Insufficient funds (including 1% fee)");
        }

        sender.setBalance(sender.getBalance().subtract(totalDebit));
        receiver.setBalance(receiver.getBalance().add(amount));
        accountRepository.saveAll(List.of(sender, receiver));

        String desc = (request.description() != null && !request.description().isBlank())
                ? request.description().trim()
                : "Transfer to " + receiver.getAccountNumber();

        return transactionService.createAccountTransaction(
                amount,
                TransactionType.TRANSFER,
                fee,
                sender.getOwner(),
                sender,
                String.valueOf(sender.getAccountNumber()),
                String.valueOf(receiver.getAccountNumber()),
                desc
        );
    }

    public Transaction convertCurrency(Long userId, ConvertRequest request) {
        String fromCode = request.fromCurrency().trim().toUpperCase();
        String toCode = request.toCurrency().trim().toUpperCase();

        if (fromCode.equals(toCode)) {
            throw new IllegalArgumentException("Source and target currencies must be different");
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Conversion amount must be greater than zero");
        }

        BigDecimal fromRate = RATES_FROM_USD.get(fromCode);
        BigDecimal toRate = RATES_FROM_USD.get(toCode);
        if (fromRate == null || toRate == null) {
            throw new IllegalArgumentException("Unsupported currency pair: " + fromCode + " -> " + toCode);
        }

        BigDecimal fee = amount.multiply(FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDebit = amount.multiply(TOTAL_MULTIPLIER).setScale(2, RoundingMode.HALF_UP);

        List<Account> userAccounts = accountRepository.findAllByOwner_Id(userId);
        Account fromAccount = userAccounts.stream()
                .filter(acc -> fromCode.equalsIgnoreCase(acc.getCurrencyCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Source account not found for currency: " + fromCode));

        Account toAccount = userAccounts.stream()
                .filter(acc -> toCode.equalsIgnoreCase(acc.getCurrencyCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Target account not found for currency: " + toCode));

        if (fromAccount.getBalance().compareTo(totalDebit) < 0) {
            throw new IllegalArgumentException("Insufficient funds for conversion (including 1% fee)");
        }

        BigDecimal convertedAmount = amount
                .multiply(toRate)
                .divide(fromRate, 2, RoundingMode.HALF_UP);

        fromAccount.setBalance(fromAccount.getBalance().subtract(totalDebit));
        toAccount.setBalance(toAccount.getBalance().add(convertedAmount));
        accountRepository.saveAll(List.of(fromAccount, toAccount));

        return transactionService.createAccountTransaction(
                amount,
                TransactionType.CONVERSION,
                fee,
                fromAccount.getOwner(),
                fromAccount,
                String.valueOf(fromAccount.getAccountNumber()),
                String.valueOf(toAccount.getAccountNumber()),
                "Converted " + fromCode + " to " + toCode + " (received " + convertedAmount + " " + toCode + ")"
        );
    }
}