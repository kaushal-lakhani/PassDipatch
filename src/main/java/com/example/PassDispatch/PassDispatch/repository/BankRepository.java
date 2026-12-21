package com.example.PassDispatch.PassDispatch.repository;

import com.example.PassDispatch.PassDispatch.entity.Bank;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankRepository extends JpaRepository<Bank, Long> {
    Optional<Bank> findByBankCode(String bankCode);
}
