package com.bank.bank_backend.repository;

import com.bank.bank_backend.entity.Card;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, Long> {

    Optional<Card> findByCardNumber(String cardNumber);

    boolean existsByCardNumber(String cardNumber);

    boolean existsByAccount_Id(Long accountId);

    boolean existsByOwner_Id(Long userId);

    List<Card> findAllByOwner_Id(Long userId);
}
