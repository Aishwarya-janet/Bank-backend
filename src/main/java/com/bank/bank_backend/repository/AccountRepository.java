package com.bank.bank_backend.repository;

import com.bank.bank_backend.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findAllByOwner_Id(Long userId);

    Optional<Account> findByAccountNumber(Long accountNumber);

    boolean existsByAccountNumber(Long accountNumber);

    boolean existsByOwner_IdAndCurrencyCodeIgnoreCase(Long userId, String currencyCode);
}