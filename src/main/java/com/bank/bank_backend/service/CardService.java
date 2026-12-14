package com.bank.bank_backend.service;

import com.bank.bank_backend.dto.card.CardRequest;
import com.bank.bank_backend.dto.common.MessageResponse;
import com.bank.bank_backend.entity.*;
import com.bank.bank_backend.repository.AccountRepository;
import com.bank.bank_backend.repository.CardRepository;
import com.bank.bank_backend.repository.CustomerRepository;
import com.bank.bank_backend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional
public class CardService {

    private static final int MAX_PIN_ATTEMPTS = 3;

    private final CardRepository cardRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final TransactionService transactionService;
    private final PasswordEncoder passwordEncoder;

    public CardService(CardRepository cardRepository,
                       AccountRepository accountRepository,
                       UserRepository userRepository,
                       CustomerRepository customerRepository,
                       TransactionService transactionService,
                       PasswordEncoder passwordEncoder) {
        this.cardRepository = cardRepository;
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.transactionService = transactionService;
        this.passwordEncoder = passwordEncoder;
    }

    public Card createCard(Long userId, CardRequest request) {
        if (request.pin() == null || !request.pin().matches("\\d{4,6}")) {
            throw new IllegalArgumentException("PIN must be 4 to 6 digits");
        }

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        Account linkedAccount = null;
        if (request.accountNumber() != null) {
            linkedAccount = accountRepository.findByAccountNumber(request.accountNumber())
                    .orElseThrow(() -> new IllegalArgumentException("Account not found: " + request.accountNumber()));
        } else {
            List<Account> accounts = accountRepository.findAllByOwner_Id(userId);
            if (!accounts.isEmpty()) {
                linkedAccount = accounts.get(0);
            }
        }

        if (linkedAccount != null && cardRepository.existsByAccount_Id(linkedAccount.getId())) {
            throw new IllegalArgumentException(
                    "Card already exists for account: " + linkedAccount.getAccountNumber()
            );
        }

        BigDecimal initialCardBalance = BigDecimal.ZERO;
        if (request.amount() != null && request.amount().compareTo(BigDecimal.ZERO) > 0) {
            initialCardBalance = request.amount().setScale(2, RoundingMode.HALF_UP);
            if (linkedAccount != null) {
                if (linkedAccount.getBalance().compareTo(initialCardBalance) < 0) {
                    throw new IllegalArgumentException("Insufficient account balance to fund card");
                }
                linkedAccount.setBalance(linkedAccount.getBalance().subtract(initialCardBalance));
                accountRepository.save(linkedAccount);
            }
        }


        String cardHolder = customerRepository.findByUser_Id(userId)
                .map(c -> (c.getFirstName() + " " + c.getLastName()).trim())
                .orElse(owner.getUsername());

        String billingAddress = (request.billingAddress() != null && !request.billingAddress().isBlank())
                ? request.billingAddress().trim()
                : customerRepository.findByUser_Id(userId)
                        .map(Customer::getAddress)
                        .orElse("Not provided");

        String cardNumber;
        do {
            long part1 = ThreadLocalRandom.current().nextLong(1000_0000L, 10000_0000L);
            long part2 = ThreadLocalRandom.current().nextLong(1000_0000L, 10000_0000L);
            cardNumber = String.format("%08d%08d", part1, part2);
        } while (cardRepository.existsByCardNumber(cardNumber));

        Card card = new Card();
        card.setCardNumber(cardNumber);
        card.setCardHolder(cardHolder);
        card.setBalance(initialCardBalance);
        card.setFailedAttempts(0);
        card.setLocked(false);
        card.setStatus("ACTIVE");
        card.setExpiryDate(LocalDate.now().plusYears(3).format(DateTimeFormatter.ofPattern("MM/yy")));
        card.setCvv(String.format("%03d", ThreadLocalRandom.current().nextInt(100, 1000)));
        card.setPin(passwordEncoder.encode(request.pin()));
        card.setBillingAddress(billingAddress);
        card.setAccount(linkedAccount);
        card.setOwner(owner);

        Card savedCard = cardRepository.save(card);

        if (initialCardBalance.compareTo(BigDecimal.ZERO) > 0) {
            transactionService.createCardTransaction(
                    initialCardBalance,
                    TransactionType.CREDIT,
                    BigDecimal.ZERO,
                    owner,
                    savedCard.getId(),
                    "Initial card funding"
            );
        }

        return savedCard;
    }

    @Transactional(readOnly = true)
    public List<Card> getUserCards(Long userId) {
        return cardRepository.findAllByOwner_Id(userId);
    }

    @Transactional(readOnly = true)
    public Card getCardByNumber(String cardNumber) {
        return cardRepository.findByCardNumber(cardNumber)
                .orElseThrow(() -> new IllegalArgumentException("Card not found: " + cardNumber));
    }

    public Transaction debit(Long userId, CardRequest request) {
        Card card = getCardByNumber(request.cardNumber());
        validateCardActive(card);
        validatePin(card, request.pin());

        BigDecimal amount = requirePositiveAmount(request.amount());
        if (card.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient card balance");
        }

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        card.setFailedAttempts(0);
        card.setBalance(card.getBalance().subtract(amount));
        cardRepository.save(card);

        return transactionService.createCardTransaction(
                amount,
                TransactionType.DEBIT,
                BigDecimal.ZERO,
                owner,
                card.getId(),
                "Card debit payment"
        );
    }

    public Transaction credit(Long userId, CardRequest request) {
        Card card = getCardByNumber(request.cardNumber());
        validateCardActive(card);

        BigDecimal amount = requirePositiveAmount(request.amount());
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        card.setBalance(card.getBalance().add(amount));
        cardRepository.save(card);

        return transactionService.createCardTransaction(
                amount,
                TransactionType.CREDIT,
                BigDecimal.ZERO,
                owner,
                card.getId(),
                "Card credit top-up"
        );
    }

    public MessageResponse changePin(CardRequest request) {
        Card card = getCardByNumber(request.cardNumber());
        if (request.pin() == null || !request.pin().matches("\\d{4,6}")) {
            throw new IllegalArgumentException("PIN must be 4 to 6 digits");
        }
        card.setPin(passwordEncoder.encode(request.pin()));
        cardRepository.save(card);
        return new MessageResponse("PIN updated successfully");
    }

    public MessageResponse blockCard(String cardNumber) {
        Card card = getCardByNumber(cardNumber);
        card.setLocked(true);
        card.setLockTime(LocalDateTime.now());
        card.setStatus("BLOCKED");
        cardRepository.save(card);
        return new MessageResponse("Card blocked successfully");
    }

    private void validateCardActive(Card card) {
        if (card.isLocked() || "BLOCKED".equalsIgnoreCase(card.getStatus())) {
            throw new IllegalArgumentException("Card is locked or blocked");
        }
    }

    private void validatePin(Card card, String rawPin) {
        if (rawPin == null || !passwordEncoder.matches(rawPin, card.getPin())) {
            int attempts = card.getFailedAttempts() + 1;
            card.setFailedAttempts(attempts);
            if (attempts >= MAX_PIN_ATTEMPTS) {
                card.setLocked(true);
                card.setLockTime(LocalDateTime.now());
                card.setStatus("BLOCKED");
            }
            cardRepository.save(card);
            throw new IllegalArgumentException("Invalid card PIN");
        }
    }

    private BigDecimal requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
