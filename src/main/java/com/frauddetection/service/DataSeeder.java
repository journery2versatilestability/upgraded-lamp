package com.frauddetection.service;

import com.frauddetection.model.FraudRule;
import com.frauddetection.model.Transaction;
import com.frauddetection.model.enums.PaymentMethod;
import com.frauddetection.repository.FraudRuleRepository;
import com.frauddetection.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DataSeeder implements CommandLineRunner {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private FraudRuleRepository fraudRuleRepository;

    @Autowired
    private FraudDetectionEngine fraudEngine;

    @Override
    public void run(String... args) {
        if (transactionRepository.count() > 0) return;

        // Seed fraud rules
        fraudRuleRepository.save(new FraudRule("High Amount", "Flag transactions above ₹50,000", "AMOUNT", 50000, 25));
        fraudRuleRepository.save(new FraudRule("Velocity Check", "More than 5 txns in 1 hour", "VELOCITY", 5, 30));
        fraudRuleRepository.save(new FraudRule("Geo Risk", "Transaction from high-risk country", "GEO", 0, 25));
        fraudRuleRepository.save(new FraudRule("IP Anomaly", "Suspicious or blacklisted IP", "DEVICE", 0, 20));
        fraudRuleRepository.save(new FraudRule("Address Mismatch", "Shipping ≠ Billing address", "PATTERN", 0, 15));
        fraudRuleRepository.save(new FraudRule("Odd Hours", "Transaction between midnight-5am", "PATTERN", 0, 10));
        fraudRuleRepository.save(new FraudRule("New Customer High Value", "First purchase > ₹10,000", "PATTERN", 10000, 20));

        // === Legitimate Transactions ===
        processSeeded(createTxn("Rahul Sharma", "rahul@gmail.com", 2500, PaymentMethod.UPI,
                "192.168.1.10", "India", "Mumbai, MH", "Mumbai, MH", "1234", LocalDateTime.now().minusDays(3)));

        processSeeded(createTxn("Priya Patel", "priya@gmail.com", 899, PaymentMethod.DEBIT_CARD,
                "103.21.5.44", "India", "Delhi, DL", "Delhi, DL", "5678", LocalDateTime.now().minusDays(2)));

        processSeeded(createTxn("Amit Kumar", "amit@outlook.com", 4999, PaymentMethod.NET_BANKING,
                "14.139.60.20", "India", "Bangalore, KA", "Bangalore, KA", null, LocalDateTime.now().minusDays(1)));

        processSeeded(createTxn("Sneha Reddy", "sneha@yahoo.com", 1200, PaymentMethod.WALLET,
                "49.37.120.5", "India", "Hyderabad, TS", "Hyderabad, TS", null, LocalDateTime.now().minusHours(12)));

        processSeeded(createTxn("Vikram Singh", "vikram@gmail.com", 7500, PaymentMethod.CREDIT_CARD,
                "106.51.33.18", "India", "Pune, MH", "Pune, MH", "9012", LocalDateTime.now().minusHours(6)));

        // === Suspicious Transactions ===
        processSeeded(createTxn("John Doe", "john@tempmail.com", 75000, PaymentMethod.CREDIT_CARD,
                "185.220.101.5", "Nigeria", "Lagos, Nigeria", "New York, USA", "4444", LocalDateTime.now().minusHours(2)));

        processSeeded(createTxn("Unknown User", "test123@fake.com", 99999, PaymentMethod.CREDIT_CARD,
                "10.0.0.1", "Unknown", "Unknown", "Unknown", null, LocalDateTime.now().minusHours(1)));

        processSeeded(createTxn("Alex Petrov", "alex@mail.ru", 55000, PaymentMethod.CREDIT_CARD,
                "91.234.56.78", "Russia", "Moscow, RU", "Delhi, IN", "3333", LocalDateTime.now().minusMinutes(30)));

        // === Medium Risk ===
        processSeeded(createTxn("Deepak Verma", "deepak@gmail.com", 25000, PaymentMethod.CREDIT_CARD,
                "203.145.60.10", "India", "Chennai, TN", "Mumbai, MH", "7777", LocalDateTime.now().minusMinutes(20)));

        processSeeded(createTxn("Meera Joshi", "meera@gmail.com", 15000, PaymentMethod.UPI,
                "117.200.45.88", "India", "Kolkata, WB", "Kolkata, WB", null,
                LocalDateTime.now().withHour(2).withMinute(30)));

        System.out.println("✅ Seeded 10 transactions + 7 fraud rules!");
    }

    private Transaction createTxn(String name, String email, double amount, PaymentMethod method,
                                   String ip, String country, String shipping, String billing,
                                   String cardLast4, LocalDateTime time) {
        Transaction txn = new Transaction();
        txn.setTransactionId("TXN-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 9999));
        txn.setCustomerName(name);
        txn.setCustomerEmail(email);
        txn.setAmount(amount);
        txn.setPaymentMethod(method);
        txn.setIpAddress(ip);
        txn.setCountry(country);
        txn.setShippingAddress(shipping);
        txn.setBillingAddress(billing);
        txn.setCardLastFour(cardLast4);
        txn.setTransactionTime(time);
        txn.setDeviceFingerprint("FP-" + (int)(Math.random() * 99999));
        return txn;
    }

    private void processSeeded(Transaction txn) {
        fraudEngine.analyzeTransaction(txn);
    }
}

