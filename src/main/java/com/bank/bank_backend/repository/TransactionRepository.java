package com.bank.bank_backend.repository;

import com.bank.bank_backend.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Page<Transaction> findAllByOwner_Id(Long userId, Pageable pageable);

    Page<Transaction> findAllByAccount_IdAndOwner_Id(Long accountId, Long userId, Pageable pageable);

    Page<Transaction> findAllByCardIdAndOwner_Id(Long cardId, Long userId, Pageable pageable);
}