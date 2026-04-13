package com.frauddetection.repository;

import com.frauddetection.model.Transaction;
import com.frauddetection.model.enums.RiskLevel;
import com.frauddetection.model.enums.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByTransactionId(String transactionId);

    List<Transaction> findByStatus(TransactionStatus status);

    List<Transaction> findByRiskLevel(RiskLevel riskLevel);

    List<Transaction> findByIsFraudulentTrue();

    List<Transaction> findByCustomerEmailOrderByTransactionTimeDesc(String email);

    List<Transaction> findAllByOrderByTransactionTimeDesc();

    List<Transaction> findByCustomerEmailAndTransactionTimeAfter(String email, LocalDateTime after);

    List<Transaction> findByIpAddressAndTransactionTimeAfter(String ip, LocalDateTime after);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.customerEmail = ?1 AND t.transactionTime > ?2")
    long countByCustomerEmailAndTimeAfter(String email, LocalDateTime after);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.isFraudulent = true")
    long countFraudulent();

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.isFraudulent = true")
    Double sumFraudulentAmount();

    @Query("SELECT AVG(t.riskScore) FROM Transaction t")
    Double averageRiskScore();
}

