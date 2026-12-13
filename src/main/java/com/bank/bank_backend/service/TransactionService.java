package com.bank.bank_backend.service;

import com.bank.bank_backend.entity.*;
import com.bank.bank_backend.repository.TransactionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public Transaction createAccountTransaction(BigDecimal amount,
                                                TransactionType type,
                                                BigDecimal fee,
                                                User owner,
                                                Account account,
                                                String sender,
                                                String receiver,
                                                String description) {
        Transaction tx = new Transaction();
        tx.setAmount(amount);
        tx.setType(type);
        tx.setFee(fee != null ? fee : BigDecimal.ZERO);
        tx.setStatus(TransactionStatus.COMPLETED);
        tx.setOwner(owner);
        tx.setAccount(account);
        tx.setSender(sender);
        tx.setReceiver(receiver);
        tx.setDescription(description);
        return transactionRepository.save(tx);
    }

    public Transaction createCardTransaction(BigDecimal amount,
                                             TransactionType type,
                                             BigDecimal fee,
                                             User owner,
                                             Long cardId,
                                             String description) {
        Transaction tx = new Transaction();
        tx.setAmount(amount);
        tx.setType(type);
        tx.setFee(fee != null ? fee : BigDecimal.ZERO);
        tx.setStatus(TransactionStatus.COMPLETED);
        tx.setOwner(owner);
        tx.setCardId(cardId);
        tx.setDescription(description);
        return transactionRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public List<Transaction> getUserTransactions(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by("createdAt").descending());
        return transactionRepository.findAllByOwner_Id(userId, pageable).getContent();
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactionsByAccount(Long accountId, Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by("createdAt").descending());
        return transactionRepository.findAllByAccount_IdAndOwner_Id(accountId, userId, pageable).getContent();
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactionsByCard(Long cardId, Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by("createdAt").descending());
        return transactionRepository.findAllByCardIdAndOwner_Id(cardId, userId, pageable).getContent();
    }
}