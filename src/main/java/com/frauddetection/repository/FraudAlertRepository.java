package com.frauddetection.repository;

import com.frauddetection.model.FraudAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {
    List<FraudAlert> findByResolvedFalseOrderByCreatedAtDesc();
    List<FraudAlert> findByTransactionIdOrderByCreatedAtDesc(Long transactionId);
    List<FraudAlert> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COUNT(a) FROM FraudAlert a WHERE a.resolved = false")
    long countUnresolved();
}

