package com.frauddetection.service;

import com.frauddetection.model.FraudAlert;
import com.frauddetection.model.Transaction;
import com.frauddetection.model.enums.PaymentMethod;
import com.frauddetection.model.enums.RiskLevel;
import com.frauddetection.model.enums.TransactionStatus;
import com.frauddetection.repository.FraudAlertRepository;
import com.frauddetection.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class FraudDetectionEngine {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private FraudAlertRepository fraudAlertRepository;

    // High-risk countries
    private static final Set<String> HIGH_RISK_COUNTRIES = Set.of(
            "Nigeria", "Russia", "North Korea", "Iran", "Syria", "Unknown"
    );

    // Suspicious IP patterns
    private static final Set<String> SUSPICIOUS_IPS = Set.of(
            "10.0.0.1", "192.168.0.1", "0.0.0.0", "127.0.0.1"
    );

    /**
     * Main fraud detection method — analyzes a transaction and returns risk score
     */
    public Transaction analyzeTransaction(Transaction txn) {
        int riskScore = 0;
        List<String> reasons = new ArrayList<>();

        // ========== RULE 1: High Amount Check ==========
        if (txn.getAmount() > 50000) {
            riskScore += 25;
            reasons.add("HIGH_AMOUNT: Transaction amount ₹" + txn.getAmount() + " exceeds ₹50,000 threshold");
        } else if (txn.getAmount() > 20000) {
            riskScore += 10;
            reasons.add("ELEVATED_AMOUNT: Transaction amount ₹" + txn.getAmount() + " is above ₹20,000");
        }

        // ========== RULE 2: Velocity Check (too many txns in short time) ==========
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        long recentTxnCount = transactionRepository.countByCustomerEmailAndTimeAfter(
                txn.getCustomerEmail(), oneHourAgo);
        if (recentTxnCount >= 5) {
            riskScore += 30;
            reasons.add("HIGH_VELOCITY: " + recentTxnCount + " transactions in last hour from same email");
        } else if (recentTxnCount >= 3) {
            riskScore += 15;
            reasons.add("ELEVATED_VELOCITY: " + recentTxnCount + " transactions in last hour");
        }

        // ========== RULE 3: Geographic Risk ==========
        if (txn.getCountry() != null && HIGH_RISK_COUNTRIES.contains(txn.getCountry())) {
            riskScore += 25;
            reasons.add("HIGH_RISK_COUNTRY: Transaction from " + txn.getCountry());
        }

        // ========== RULE 4: IP Address Check ==========
        if (txn.getIpAddress() != null && SUSPICIOUS_IPS.contains(txn.getIpAddress())) {
            riskScore += 20;
            reasons.add("SUSPICIOUS_IP: Transaction from suspicious IP " + txn.getIpAddress());
        }

        // ========== RULE 5: Multiple IPs from same email ==========
        List<Transaction> recentFromEmail = transactionRepository
                .findByCustomerEmailAndTransactionTimeAfter(txn.getCustomerEmail(), oneHourAgo);
        long uniqueIPs = recentFromEmail.stream()
                .map(Transaction::getIpAddress)
                .distinct().count();
        if (uniqueIPs >= 3) {
            riskScore += 20;
            reasons.add("MULTIPLE_IPS: " + uniqueIPs + " different IPs used by same customer in 1 hour");
        }

        // ========== RULE 6: Address Mismatch ==========
        if (txn.getShippingAddress() != null && txn.getBillingAddress() != null
                && !txn.getShippingAddress().equalsIgnoreCase(txn.getBillingAddress())) {
            riskScore += 15;
            reasons.add("ADDRESS_MISMATCH: Shipping and billing addresses don't match");
        }

        // ========== RULE 7: Odd Hours (midnight - 5am) ==========
        int hour = txn.getTransactionTime().getHour();
        if (hour >= 0 && hour < 5) {
            riskScore += 10;
            reasons.add("ODD_HOURS: Transaction at " + hour + ":00 (midnight-5am window)");
        }

        // ========== RULE 8: New Customer Large Purchase ==========
        List<Transaction> customerHistory = transactionRepository
                .findByCustomerEmailOrderByTransactionTimeDesc(txn.getCustomerEmail());
        if (customerHistory.size() <= 1 && txn.getAmount() > 10000) {
            riskScore += 20;
            reasons.add("NEW_CUSTOMER_HIGH_VALUE: First-time customer with ₹" + txn.getAmount() + " purchase");
        }

        // ========== RULE 9: Round Amount (often bot transactions) ==========
        if (txn.getAmount() % 1000 == 0 && txn.getAmount() >= 5000) {
            riskScore += 5;
            reasons.add("ROUND_AMOUNT: Exact round amount ₹" + (int) txn.getAmount());
        }

        // ========== RULE 10: Credit Card without last 4 digits ==========
        if ((txn.getPaymentMethod() == PaymentMethod.CREDIT_CARD
                || txn.getPaymentMethod() == PaymentMethod.DEBIT_CARD)
                && (txn.getCardLastFour() == null || txn.getCardLastFour().isBlank())) {
            riskScore += 15;
            reasons.add("MISSING_CARD_INFO: Card payment without card details");
        }

        // Cap risk score at 100
        riskScore = Math.min(riskScore, 100);

        // Set risk level based on score
        RiskLevel riskLevel;
        TransactionStatus status;
        if (riskScore >= 75) {
            riskLevel = RiskLevel.CRITICAL;
            status = TransactionStatus.BLOCKED;
        } else if (riskScore >= 50) {
            riskLevel = RiskLevel.HIGH;
            status = TransactionStatus.FLAGGED;
        } else if (riskScore >= 25) {
            riskLevel = RiskLevel.MEDIUM;
            status = TransactionStatus.UNDER_REVIEW;
        } else {
            riskLevel = RiskLevel.LOW;
            status = TransactionStatus.APPROVED;
        }

        // Update transaction
        txn.setRiskScore(riskScore);
        txn.setRiskLevel(riskLevel);
        txn.setStatus(status);
        txn.setFraudulent(riskScore >= 75);
        txn.setRiskReasons(String.join("; ", reasons));

        Transaction saved = transactionRepository.save(txn);

        // Create alerts for high-risk transactions
        if (riskScore >= 50) {
            for (String reason : reasons) {
                FraudAlert alert = new FraudAlert();
                alert.setTransaction(saved);
                String type = reason.contains(":") ? reason.substring(0, reason.indexOf(":")) : "GENERAL";
                alert.setAlertType(type);
                alert.setAlertMessage(reason);
                alert.setSeverity(riskScore >= 75 ? 5 : (riskScore >= 50 ? 4 : 3));
                fraudAlertRepository.save(alert);
            }
        }

        return saved;
    }
}

