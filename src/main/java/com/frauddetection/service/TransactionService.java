package com.frauddetection.service;

import com.frauddetection.model.FraudAlert;
import com.frauddetection.model.FraudRule;
import com.frauddetection.model.Transaction;
import com.frauddetection.model.enums.RiskLevel;
import com.frauddetection.model.enums.TransactionStatus;
import com.frauddetection.repository.FraudAlertRepository;
import com.frauddetection.repository.FraudRuleRepository;
import com.frauddetection.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class TransactionService {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private FraudRuleRepository fraudRuleRepository;

    @Autowired
    private FraudAlertRepository fraudAlertRepository;

    @Autowired
    private FraudDetectionEngine fraudEngine;

    // ===== Transaction CRUD =====

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAllByOrderByTransactionTimeDesc();
    }

    public Optional<Transaction> getById(Long id) {
        return transactionRepository.findById(id);
    }

    @Transactional
    public Transaction processTransaction(Transaction txn) {
        // Generate unique transaction ID
        txn.setTransactionId("TXN-" + System.currentTimeMillis());
        txn.setTransactionTime(LocalDateTime.now());

        // Run through fraud detection engine
        return fraudEngine.analyzeTransaction(txn);
    }

    public List<Transaction> getFlaggedTransactions() {
        List<Transaction> flagged = new ArrayList<>();
        flagged.addAll(transactionRepository.findByStatus(TransactionStatus.FLAGGED));
        flagged.addAll(transactionRepository.findByStatus(TransactionStatus.BLOCKED));
        flagged.addAll(transactionRepository.findByStatus(TransactionStatus.UNDER_REVIEW));
        flagged.sort((a, b) -> b.getTransactionTime().compareTo(a.getTransactionTime()));
        return flagged;
    }

    public List<Transaction> getFraudulentTransactions() {
        return transactionRepository.findByIsFraudulentTrue();
    }

    @Transactional
    public Transaction updateStatus(Long id, TransactionStatus status, String reviewer) {
        Transaction txn = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
        txn.setStatus(status);
        txn.setReviewedAt(LocalDateTime.now());
        txn.setReviewedBy(reviewer);
        if (status == TransactionStatus.BLOCKED) {
            txn.setFraudulent(true);
        }
        return transactionRepository.save(txn);
    }

    // ===== Fraud Rules =====

    public List<FraudRule> getAllRules() {
        return fraudRuleRepository.findAll();
    }

    public Optional<FraudRule> getRuleById(Long id) {
        return fraudRuleRepository.findById(id);
    }

    @Transactional
    public FraudRule saveRule(FraudRule rule) {
        return fraudRuleRepository.save(rule);
    }

    @Transactional
    public void deleteRule(Long id) {
        fraudRuleRepository.deleteById(id);
    }

    @Transactional
    public FraudRule toggleRule(Long id) {
        FraudRule rule = fraudRuleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Rule not found"));
        rule.setEnabled(!rule.isEnabled());
        return fraudRuleRepository.save(rule);
    }

    // ===== Alerts =====

    public List<FraudAlert> getAllAlerts() {
        return fraudAlertRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<FraudAlert> getUnresolvedAlerts() {
        return fraudAlertRepository.findByResolvedFalseOrderByCreatedAtDesc();
    }

    @Transactional
    public FraudAlert resolveAlert(Long alertId, String resolvedBy, String resolution) {
        FraudAlert alert = fraudAlertRepository.findById(alertId)
                .orElseThrow(() -> new RuntimeException("Alert not found"));
        alert.setResolved(true);
        alert.setResolvedBy(resolvedBy);
        alert.setResolution(resolution);
        alert.setResolvedAt(LocalDateTime.now());
        return fraudAlertRepository.save(alert);
    }

    // ===== Dashboard Stats =====

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        long total = transactionRepository.count();
        long fraudulent = transactionRepository.countFraudulent();
        Double fraudAmount = transactionRepository.sumFraudulentAmount();
        Double avgRisk = transactionRepository.averageRiskScore();
        long unresolvedAlerts = fraudAlertRepository.countUnresolved();

        stats.put("totalTransactions", total);
        stats.put("fraudulentCount", fraudulent);
        stats.put("fraudRate", total > 0 ? Math.round((fraudulent * 100.0) / total * 10.0) / 10.0 : 0);
        stats.put("fraudAmount", fraudAmount != null ? fraudAmount : 0.0);
        stats.put("avgRiskScore", avgRisk != null ? Math.round(avgRisk * 10.0) / 10.0 : 0.0);
        stats.put("unresolvedAlerts", unresolvedAlerts);

        // Count by risk level
        stats.put("lowRisk", transactionRepository.findByRiskLevel(RiskLevel.LOW).size());
        stats.put("mediumRisk", transactionRepository.findByRiskLevel(RiskLevel.MEDIUM).size());
        stats.put("highRisk", transactionRepository.findByRiskLevel(RiskLevel.HIGH).size());
        stats.put("criticalRisk", transactionRepository.findByRiskLevel(RiskLevel.CRITICAL).size());

        return stats;
    }
}

