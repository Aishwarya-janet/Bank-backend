package com.bank.bank_backend.repository;

import com.bank.bank_backend.entity.BankEmployee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankEmployeeRepository extends JpaRepository<BankEmployee, Long> {
    Optional<BankEmployee> findByUser_Id(Long userId);
}