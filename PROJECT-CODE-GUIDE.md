# 📘 Payment Fraud Detection — Complete Project Code Guide

> **Project:** E-Commerce Payment Fraud Detection System  
> **Tech Stack:** Java 17, Spring Boot 3.2.5, Thymeleaf, JPA/Hibernate, H2 Database  
> **Architecture:** Rule-Based Risk Scoring Engine with MVC Pattern  
> **Date:** April 2026

---

## 📁 Table of Contents

1. [Project Configuration (pom.xml)](#1-project-configuration)
2. [Application Entry Point](#2-application-entry-point)
3. [Enums (Constants)](#3-enums)
4. [Model Layer (Entities)](#4-model-layer)
5. [Repository Layer (Data Access)](#5-repository-layer)
6. [Service Layer (Business Logic)](#6-service-layer)
7. [Fraud Detection Engine (Core Algorithm)](#7-fraud-detection-engine)
8. [Data Seeder (Sample Data)](#8-data-seeder)
9. [Controller Layer (HTTP Handlers)](#9-controller-layer)
10. [View Layer (Thymeleaf Templates)](#10-view-layer)
11. [CSS Stylesheet](#11-css-stylesheet)
12. [Application Properties](#12-application-properties)
13. [Architecture Diagram](#13-architecture-diagram)
14. [URL Reference & Annotations](#14-reference)

---

## 1. Project Configuration

### `pom.xml`

> **Concept:** Maven build file. Defines project metadata, Java version, and all library dependencies. The `spring-boot-starter-parent` provides sensible defaults so we don't configure each library version manually.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.5</version>
        <relativePath/>
    </parent>

    <groupId>com.frauddetection</groupId>
    <artifactId>payment-fraud-detection</artifactId>
    <version>1.0.0</version>
    <name>Payment Fraud Detection</name>
    <description>E-Commerce Payment Fraud Detection System using Rule-Based Risk Scoring</description>

    <properties>
        <java.version>17</java.version>
    </properties>

    <dependencies>
        <!-- Embedded Tomcat + Spring MVC for web requests -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <!-- Thymeleaf: server-side HTML template engine -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-thymeleaf</artifactId>
        </dependency>

        <!-- JPA + Hibernate: maps Java objects to database tables -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>

        <!-- H2: in-memory database, zero setup needed -->
        <dependency>
            <groupId>com.h2database</groupId>
            <artifactId>h2</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- Bean validation: @NotNull, @Email, @Size -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- DevTools: auto-restart during development -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-devtools</artifactId>
            <scope>runtime</scope>
            <optional>true</optional>
        </dependency>

        <!-- JUnit 5 + Mockito for testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

---

## 2. Application Entry Point

### `FraudDetectionApplication.java`

> **Concept:** `@SpringBootApplication` combines three annotations: `@Configuration` (Java-based config), `@EnableAutoConfiguration` (auto-configures beans based on classpath), and `@ComponentScan` (scans for `@Controller`, `@Service`, `@Repository` beans). `SpringApplication.run()` boots the embedded Tomcat server.

**File:** `src/main/java/com/frauddetection/FraudDetectionApplication.java`

```java
package com.frauddetection;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FraudDetectionApplication {
    public static void main(String[] args) {
        SpringApplication.run(FraudDetectionApplication.class, args);
    }
}
```

**What happens on startup:**
1. Spring scans `com.frauddetection` package for components
2. Auto-configures H2 database, JPA, Thymeleaf
3. Starts embedded Tomcat on port 8080
4. `DataSeeder.run()` populates 10 sample transactions + 7 fraud rules

---

## 3. Enums

> **Concept:** Enums are fixed sets of constants. They replace magic strings/numbers with type-safe values. Used in entity fields with `@Enumerated(EnumType.STRING)` so the database stores the enum name (e.g., "HIGH") instead of an integer.

### 3.1 `RiskLevel.java`

**File:** `src/main/java/com/frauddetection/model/enums/RiskLevel.java`

```java
package com.frauddetection.model.enums;

public enum RiskLevel {
    LOW,       // Score 0-24:  safe transaction
    MEDIUM,    // Score 25-49: needs review
    HIGH,      // Score 50-74: flagged
    CRITICAL   // Score 75-100: auto-blocked
}
```

### 3.2 `TransactionStatus.java`

**File:** `src/main/java/com/frauddetection/model/enums/TransactionStatus.java`

```java
package com.frauddetection.model.enums;

public enum TransactionStatus {
    PENDING,       // Not yet analyzed
    APPROVED,      // Passed fraud checks
    FLAGGED,       // Suspicious, needs human review
    BLOCKED,       // Auto-blocked by engine
    UNDER_REVIEW   // Being reviewed by analyst
}
```

### 3.3 `PaymentMethod.java`

**File:** `src/main/java/com/frauddetection/model/enums/PaymentMethod.java`

```java
package com.frauddetection.model.enums;

public enum PaymentMethod {
    CREDIT_CARD,
    DEBIT_CARD,
    UPI,
    NET_BANKING,
    WALLET,
    COD            // Cash on Delivery
}
```

---

## 4. Model Layer

> **Concept:** The Model layer represents database tables as Java classes. Each `@Entity` class maps to a table. `@Id` + `@GeneratedValue` creates an auto-increment primary key. `@ManyToOne` creates a foreign key relationship. `@Enumerated(EnumType.STRING)` stores enum values as readable strings in the DB.

### 4.1 `Transaction.java` — Core Entity

> This is the main entity. Every payment transaction is stored here with customer info, payment details, geographic data, and the fraud analysis result (risk score, risk level, status, reasons).

**File:** `src/main/java/com/frauddetection/model/Transaction.java`

```java
package com.frauddetection.model;

import com.frauddetection.model.enums.*;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String transactionId;      // Unique reference like "TXN-1712999..."

    // ===== Customer Info =====
    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String customerEmail;

    // ===== Payment Info =====
    @Column(nullable = false)
    private double amount;

    @Column(nullable = false)
    private String currency;           // INR, USD, etc.

    @Enumerated(EnumType.STRING)       // Stores "CREDIT_CARD" not 0
    private PaymentMethod paymentMethod;

    private String cardLastFour;       // Last 4 digits: "1234"

    // ===== Geographic / Device Info =====
    @Column(nullable = false)
    private String ipAddress;

    private String country;

    private String deviceFingerprint;  // Unique device identifier

    private String shippingAddress;

    private String billingAddress;

    // ===== Fraud Analysis Results (set by FraudDetectionEngine) =====
    @Enumerated(EnumType.STRING)
    private TransactionStatus status;  // APPROVED, FLAGGED, BLOCKED, etc.

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;       // LOW, MEDIUM, HIGH, CRITICAL

    private int riskScore;             // 0-100 numeric score

    @Column(length = 2000)
    private String riskReasons;        // Semicolon-separated reasons

    private boolean isFraudulent;      // true if score >= 75

    // ===== Timestamps =====
    private LocalDateTime transactionTime;

    private LocalDateTime reviewedAt;

    private String reviewedBy;         // Analyst who reviewed

    public Transaction() {
        this.transactionTime = LocalDateTime.now();
        this.status = TransactionStatus.PENDING;
        this.currency = "INR";
        this.isFraudulent = false;
    }

    // ... Getters and Setters for all fields ...
}
```

**Database Table:**
```sql
CREATE TABLE transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id VARCHAR(255) NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    amount DOUBLE NOT NULL,
    currency VARCHAR(255) NOT NULL,
    payment_method VARCHAR(50),         -- enum stored as string
    card_last_four VARCHAR(4),
    ip_address VARCHAR(255) NOT NULL,
    country VARCHAR(255),
    device_fingerprint VARCHAR(255),
    shipping_address VARCHAR(255),
    billing_address VARCHAR(255),
    status VARCHAR(50),                 -- APPROVED, FLAGGED, BLOCKED
    risk_level VARCHAR(50),             -- LOW, MEDIUM, HIGH, CRITICAL
    risk_score INT,                     -- 0-100
    risk_reasons VARCHAR(2000),
    is_fraudulent BOOLEAN,
    transaction_time TIMESTAMP,
    reviewed_at TIMESTAMP,
    reviewed_by VARCHAR(255)
);
```

---

### 4.2 `FraudRule.java` — Configurable Rules

> Stores the fraud detection rules. Each rule has a type (AMOUNT, VELOCITY, GEO, DEVICE, PATTERN), a threshold value, and risk points that get added to the score when triggered.

**File:** `src/main/java/com/frauddetection/model/FraudRule.java`

```java
package com.frauddetection.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "fraud_rules")
public class FraudRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ruleName;           // e.g., "High Amount Check"

    @Column(length = 500)
    private String description;        // Human-readable explanation

    @Column(nullable = false)
    private String ruleType;           // AMOUNT, VELOCITY, GEO, DEVICE, PATTERN

    private double thresholdValue;     // e.g., 50000 for amount threshold

    private int riskPoints;            // Points added to risk score when triggered

    private boolean enabled;           // Can be toggled on/off

    private LocalDateTime createdAt;

    public FraudRule() {
        this.enabled = true;
        this.createdAt = LocalDateTime.now();
    }

    public FraudRule(String ruleName, String description, String ruleType,
                     double thresholdValue, int riskPoints) {
        this();
        this.ruleName = ruleName;
        this.description = description;
        this.ruleType = ruleType;
        this.thresholdValue = thresholdValue;
        this.riskPoints = riskPoints;
    }

    // ... Getters and Setters ...
}
```

---

### 4.3 `FraudAlert.java` — Alert Entity

> Auto-generated when a transaction scores HIGH or CRITICAL. Analysts can resolve alerts as "False Positive" or "Fraud Confirmed". Has a `@ManyToOne` relationship with Transaction — many alerts can belong to one transaction.

**File:** `src/main/java/com/frauddetection/model/FraudAlert.java`

```java
package com.frauddetection.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "fraud_alerts")
public class FraudAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)    // Many alerts → one transaction
    @JoinColumn(name = "transaction_id")  // Foreign key column
    private Transaction transaction;

    @Column(nullable = false)
    private String alertType;         // HIGH_AMOUNT, VELOCITY, GEO_MISMATCH, etc.

    @Column(length = 1000)
    private String alertMessage;      // Full description of the alert

    private int severity;             // 1-5 scale

    private boolean resolved;         // Has an analyst reviewed it?

    private String resolvedBy;        // Who resolved it

    private String resolution;        // FRAUD_CONFIRMED or FALSE_POSITIVE

    private LocalDateTime createdAt;

    private LocalDateTime resolvedAt;

    public FraudAlert() {
        this.createdAt = LocalDateTime.now();
        this.resolved = false;
    }

    // ... Getters and Setters ...
}
```

**Entity Relationship Diagram:**
```
┌──────────────────┐       ┌──────────────────┐       ┌──────────────────┐
│   TRANSACTIONS   │       │   FRAUD_ALERTS   │       │   FRAUD_RULES    │
├──────────────────┤       ├──────────────────┤       ├──────────────────┤
│ id (PK)          │──┐    │ id (PK)          │       │ id (PK)          │
│ transaction_id   │  │    │ transaction_id(FK)│──┘    │ rule_name        │
│ customer_name    │  │    │ alert_type       │       │ rule_type        │
│ customer_email   │  │    │ alert_message    │       │ description      │
│ amount           │  │    │ severity (1-5)   │       │ threshold_value  │
│ payment_method   │  │    │ resolved         │       │ risk_points      │
│ ip_address       │  │    │ resolved_by      │       │ enabled          │
│ country          │  │    │ resolution       │       │ created_at       │
│ risk_score (0-100)│  │    │ created_at       │       └──────────────────┘
│ risk_level       │  │    │ resolved_at      │
│ status           │  │    └──────────────────┘
│ is_fraudulent    │  │
│ risk_reasons     │  └── One Transaction → Many Alerts
│ transaction_time │
└──────────────────┘
```

---

## 5. Repository Layer

> **Concept:** Repositories handle all database operations. By extending `JpaRepository<Entity, IdType>`, Spring auto-generates CRUD methods. Custom queries are created just by naming the method — Spring reads the method name and generates SQL automatically. For complex queries, `@Query` with JPQL is used.

### 5.1 `TransactionRepository.java`

**File:** `src/main/java/com/frauddetection/repository/TransactionRepository.java`

```java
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
    // FREE from JpaRepository: save(), findAll(), findById(), deleteById(), count()

    // Spring generates: SELECT * FROM transactions WHERE transaction_id = ?
    Optional<Transaction> findByTransactionId(String transactionId);

    // SELECT * FROM transactions WHERE status = ?
    List<Transaction> findByStatus(TransactionStatus status);

    // SELECT * FROM transactions WHERE risk_level = ?
    List<Transaction> findByRiskLevel(RiskLevel riskLevel);

    // SELECT * FROM transactions WHERE is_fraudulent = true
    List<Transaction> findByIsFraudulentTrue();

    // SELECT * FROM transactions WHERE customer_email = ? ORDER BY transaction_time DESC
    List<Transaction> findByCustomerEmailOrderByTransactionTimeDesc(String email);

    // SELECT * FROM transactions ORDER BY transaction_time DESC
    List<Transaction> findAllByOrderByTransactionTimeDesc();

    // Used by velocity check: recent txns from same email
    List<Transaction> findByCustomerEmailAndTransactionTimeAfter(String email, LocalDateTime after);

    // Used by IP check: recent txns from same IP
    List<Transaction> findByIpAddressAndTransactionTimeAfter(String ip, LocalDateTime after);

    // Custom JPQL queries for dashboard stats
    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.customerEmail = ?1 AND t.transactionTime > ?2")
    long countByCustomerEmailAndTimeAfter(String email, LocalDateTime after);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.isFraudulent = true")
    long countFraudulent();

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.isFraudulent = true")
    Double sumFraudulentAmount();

    @Query("SELECT AVG(t.riskScore) FROM Transaction t")
    Double averageRiskScore();
}
```

### 5.2 `FraudRuleRepository.java`

**File:** `src/main/java/com/frauddetection/repository/FraudRuleRepository.java`

```java
package com.frauddetection.repository;

import com.frauddetection.model.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FraudRuleRepository extends JpaRepository<FraudRule, Long> {
    List<FraudRule> findByEnabledTrue();     // Only active rules
    List<FraudRule> findByRuleType(String ruleType);
}
```

### 5.3 `FraudAlertRepository.java`

**File:** `src/main/java/com/frauddetection/repository/FraudAlertRepository.java`

```java
package com.frauddetection.repository;

import com.frauddetection.model.FraudAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {
    List<FraudAlert> findByResolvedFalseOrderByCreatedAtDesc();  // Open alerts
    List<FraudAlert> findByTransactionIdOrderByCreatedAtDesc(Long transactionId);
    List<FraudAlert> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COUNT(a) FROM FraudAlert a WHERE a.resolved = false")
    long countUnresolved();
}
```

---

## 6. Service Layer

### `TransactionService.java`

> **Concept:** The Service layer contains business logic and coordinates between controllers and repositories. `@Transactional` ensures database operations are atomic — if any step fails, everything rolls back. This service handles CRUD for transactions, rules, alerts, and computes dashboard statistics.

**File:** `src/main/java/com/frauddetection/service/TransactionService.java`

```java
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

    @Autowired private TransactionRepository transactionRepository;
    @Autowired private FraudRuleRepository fraudRuleRepository;
    @Autowired private FraudAlertRepository fraudAlertRepository;
    @Autowired private FraudDetectionEngine fraudEngine;

    // ===== Transaction Operations =====

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAllByOrderByTransactionTimeDesc();
    }

    public Optional<Transaction> getById(Long id) {
        return transactionRepository.findById(id);
    }

    @Transactional
    public Transaction processTransaction(Transaction txn) {
        txn.setTransactionId("TXN-" + System.currentTimeMillis());
        txn.setTransactionTime(LocalDateTime.now());
        return fraudEngine.analyzeTransaction(txn);  // Run through fraud engine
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
        if (status == TransactionStatus.BLOCKED) txn.setFraudulent(true);
        return transactionRepository.save(txn);
    }

    // ===== Rule Operations =====

    public List<FraudRule> getAllRules() { return fraudRuleRepository.findAll(); }

    @Transactional
    public FraudRule saveRule(FraudRule rule) { return fraudRuleRepository.save(rule); }

    @Transactional
    public void deleteRule(Long id) { fraudRuleRepository.deleteById(id); }

    @Transactional
    public FraudRule toggleRule(Long id) {
        FraudRule rule = fraudRuleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Rule not found"));
        rule.setEnabled(!rule.isEnabled());
        return fraudRuleRepository.save(rule);
    }

    // ===== Alert Operations =====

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

    // ===== Dashboard Statistics =====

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
        stats.put("lowRisk", transactionRepository.findByRiskLevel(RiskLevel.LOW).size());
        stats.put("mediumRisk", transactionRepository.findByRiskLevel(RiskLevel.MEDIUM).size());
        stats.put("highRisk", transactionRepository.findByRiskLevel(RiskLevel.HIGH).size());
        stats.put("criticalRisk", transactionRepository.findByRiskLevel(RiskLevel.CRITICAL).size());
        return stats;
    }
}
```

---

## 7. Fraud Detection Engine

### `FraudDetectionEngine.java` — ⭐ Core Algorithm

> **Concept:** This is the heart of the application. It implements a **rule-based risk scoring engine**. Each incoming transaction is checked against 10 fraud rules. Each triggered rule adds points to a cumulative risk score (0–100). Based on the final score, the transaction is classified into a risk level and assigned a status. Alerts are auto-created for high-risk transactions.

**File:** `src/main/java/com/frauddetection/service/FraudDetectionEngine.java`

```java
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
import java.util.List;
import java.util.Set;

@Service
public class FraudDetectionEngine {

    @Autowired private TransactionRepository transactionRepository;
    @Autowired private FraudAlertRepository fraudAlertRepository;

    // Countries known for high fraud rates
    private static final Set<String> HIGH_RISK_COUNTRIES = Set.of(
            "Nigeria", "Russia", "North Korea", "Iran", "Syria", "Unknown"
    );

    // IPs that are known proxies/VPNs or invalid
    private static final Set<String> SUSPICIOUS_IPS = Set.of(
            "10.0.0.1", "192.168.0.1", "0.0.0.0", "127.0.0.1"
    );

    /**
     * MAIN METHOD: Analyzes a transaction and returns it with risk score set.
     *
     * Algorithm:
     *   1. Start with riskScore = 0
     *   2. Apply each rule — if triggered, add its risk points
     *   3. Cap score at 100
     *   4. Map score to risk level and status
     *   5. Save transaction
     *   6. Generate alerts for score >= 50
     */
    public Transaction analyzeTransaction(Transaction txn) {
        int riskScore = 0;
        List<String> reasons = new ArrayList<>();

        // ========== RULE 1: High Amount (score +25 if > ₹50,000) ==========
        // Fraudsters often make large purchases before card is reported stolen
        if (txn.getAmount() > 50000) {
            riskScore += 25;
            reasons.add("HIGH_AMOUNT: Transaction amount ₹" + txn.getAmount()
                        + " exceeds ₹50,000 threshold");
        } else if (txn.getAmount() > 20000) {
            riskScore += 10;
            reasons.add("ELEVATED_AMOUNT: Transaction amount ₹" + txn.getAmount()
                        + " is above ₹20,000");
        }

        // ========== RULE 2: Velocity Check (score +30 if 5+ txns/hour) ==========
        // Bots or stolen cards often generate rapid-fire transactions
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        long recentTxnCount = transactionRepository
                .countByCustomerEmailAndTimeAfter(txn.getCustomerEmail(), oneHourAgo);
        if (recentTxnCount >= 5) {
            riskScore += 30;
            reasons.add("HIGH_VELOCITY: " + recentTxnCount
                        + " transactions in last hour from same email");
        } else if (recentTxnCount >= 3) {
            riskScore += 15;
            reasons.add("ELEVATED_VELOCITY: " + recentTxnCount
                        + " transactions in last hour");
        }

        // ========== RULE 3: Geographic Risk (score +25) ==========
        // Transactions from sanctioned or high-fraud countries
        if (txn.getCountry() != null && HIGH_RISK_COUNTRIES.contains(txn.getCountry())) {
            riskScore += 25;
            reasons.add("HIGH_RISK_COUNTRY: Transaction from " + txn.getCountry());
        }

        // ========== RULE 4: Suspicious IP (score +20) ==========
        // Known proxy/VPN or invalid IP addresses
        if (txn.getIpAddress() != null && SUSPICIOUS_IPS.contains(txn.getIpAddress())) {
            riskScore += 20;
            reasons.add("SUSPICIOUS_IP: Transaction from suspicious IP "
                        + txn.getIpAddress());
        }

        // ========== RULE 5: Multiple IPs from Same Email (score +20) ==========
        // Same customer using 3+ different IPs in 1 hour = account takeover
        List<Transaction> recentFromEmail = transactionRepository
                .findByCustomerEmailAndTransactionTimeAfter(txn.getCustomerEmail(), oneHourAgo);
        long uniqueIPs = recentFromEmail.stream()
                .map(Transaction::getIpAddress).distinct().count();
        if (uniqueIPs >= 3) {
            riskScore += 20;
            reasons.add("MULTIPLE_IPS: " + uniqueIPs
                        + " different IPs used by same customer in 1 hour");
        }

        // ========== RULE 6: Address Mismatch (score +15) ==========
        // Shipping to a different address than billing = potential fraud
        if (txn.getShippingAddress() != null && txn.getBillingAddress() != null
                && !txn.getShippingAddress().equalsIgnoreCase(txn.getBillingAddress())) {
            riskScore += 15;
            reasons.add("ADDRESS_MISMATCH: Shipping and billing addresses don't match");
        }

        // ========== RULE 7: Odd Hours (score +10) ==========
        // Transactions between midnight-5am are statistically more fraudulent
        int hour = txn.getTransactionTime().getHour();
        if (hour >= 0 && hour < 5) {
            riskScore += 10;
            reasons.add("ODD_HOURS: Transaction at " + hour
                        + ":00 (midnight-5am window)");
        }

        // ========== RULE 8: New Customer + Large Purchase (score +20) ==========
        // First-time buyer making an expensive purchase
        List<Transaction> customerHistory = transactionRepository
                .findByCustomerEmailOrderByTransactionTimeDesc(txn.getCustomerEmail());
        if (customerHistory.size() <= 1 && txn.getAmount() > 10000) {
            riskScore += 20;
            reasons.add("NEW_CUSTOMER_HIGH_VALUE: First-time customer with ₹"
                        + txn.getAmount() + " purchase");
        }

        // ========== RULE 9: Round Amount (score +5) ==========
        // Bot transactions often use exact round numbers
        if (txn.getAmount() % 1000 == 0 && txn.getAmount() >= 5000) {
            riskScore += 5;
            reasons.add("ROUND_AMOUNT: Exact round amount ₹" + (int) txn.getAmount());
        }

        // ========== RULE 10: Missing Card Info (score +15) ==========
        // Card payment without providing card details is suspicious
        if ((txn.getPaymentMethod() == PaymentMethod.CREDIT_CARD
                || txn.getPaymentMethod() == PaymentMethod.DEBIT_CARD)
                && (txn.getCardLastFour() == null || txn.getCardLastFour().isBlank())) {
            riskScore += 15;
            reasons.add("MISSING_CARD_INFO: Card payment without card details");
        }

        // ========== Score Calculation ==========
        riskScore = Math.min(riskScore, 100);  // Cap at 100

        // Map score → risk level & status
        RiskLevel riskLevel;
        TransactionStatus status;
        if (riskScore >= 75) {
            riskLevel = RiskLevel.CRITICAL;
            status = TransactionStatus.BLOCKED;       // Auto-block
        } else if (riskScore >= 50) {
            riskLevel = RiskLevel.HIGH;
            status = TransactionStatus.FLAGGED;        // Needs review
        } else if (riskScore >= 25) {
            riskLevel = RiskLevel.MEDIUM;
            status = TransactionStatus.UNDER_REVIEW;   // Monitor
        } else {
            riskLevel = RiskLevel.LOW;
            status = TransactionStatus.APPROVED;       // Safe
        }

        // Update the transaction object
        txn.setRiskScore(riskScore);
        txn.setRiskLevel(riskLevel);
        txn.setStatus(status);
        txn.setFraudulent(riskScore >= 75);
        txn.setRiskReasons(String.join("; ", reasons));

        Transaction saved = transactionRepository.save(txn);

        // Auto-generate alerts for risky transactions
        if (riskScore >= 50) {
            for (String reason : reasons) {
                FraudAlert alert = new FraudAlert();
                alert.setTransaction(saved);
                String type = reason.contains(":")
                        ? reason.substring(0, reason.indexOf(":")) : "GENERAL";
                alert.setAlertType(type);
                alert.setAlertMessage(reason);
                alert.setSeverity(riskScore >= 75 ? 5 : 4);
                fraudAlertRepository.save(alert);
            }
        }

        return saved;
    }
}
```

**Scoring Flow Diagram:**
```
Transaction Input
       │
       ▼
┌──────────────────────────────────────────────────┐
│            FRAUD DETECTION ENGINE                 │
│                                                   │
│  riskScore = 0                                    │
│                                                   │
│  Rule 1: Amount > ₹50K?         → +25 points     │
│  Rule 2: 5+ txns in 1 hour?     → +30 points     │
│  Rule 3: High-risk country?      → +25 points     │
│  Rule 4: Suspicious IP?          → +20 points     │
│  Rule 5: Multiple IPs?           → +20 points     │
│  Rule 6: Address mismatch?       → +15 points     │
│  Rule 7: Odd hours (0-5am)?      → +10 points     │
│  Rule 8: New customer + high $?  → +20 points     │
│  Rule 9: Round amount?           → +5 points      │
│  Rule 10: Missing card info?     → +15 points     │
│                                                   │
│  Total Score (capped at 100)                      │
│                                                   │
│  0-24  → LOW      → APPROVED                     │
│  25-49 → MEDIUM   → UNDER_REVIEW                 │
│  50-74 → HIGH     → FLAGGED + Alerts Generated   │
│  75-100→ CRITICAL → BLOCKED + Alerts Generated   │
└──────────────────────────────────────────────────┘
       │
       ▼
  Saved to DB + Alerts Created
```

---

## 8. Data Seeder

### `DataSeeder.java`

> **Concept:** Implements `CommandLineRunner` — Spring calls `run()` on startup. Seeds the database with 7 fraud rules and 10 sample transactions (5 legitimate, 3 suspicious, 2 medium-risk) so the app has data to display immediately.

**File:** `src/main/java/com/frauddetection/service/DataSeeder.java`

```java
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

    @Autowired private TransactionRepository transactionRepository;
    @Autowired private FraudRuleRepository fraudRuleRepository;
    @Autowired private FraudDetectionEngine fraudEngine;

    @Override
    public void run(String... args) {
        if (transactionRepository.count() > 0) return; // Skip if already seeded

        // === Seed 7 Fraud Rules ===
        fraudRuleRepository.save(new FraudRule("High Amount",
            "Flag transactions above ₹50,000", "AMOUNT", 50000, 25));
        fraudRuleRepository.save(new FraudRule("Velocity Check",
            "More than 5 txns in 1 hour", "VELOCITY", 5, 30));
        fraudRuleRepository.save(new FraudRule("Geo Risk",
            "Transaction from high-risk country", "GEO", 0, 25));
        fraudRuleRepository.save(new FraudRule("IP Anomaly",
            "Suspicious or blacklisted IP", "DEVICE", 0, 20));
        fraudRuleRepository.save(new FraudRule("Address Mismatch",
            "Shipping ≠ Billing address", "PATTERN", 0, 15));
        fraudRuleRepository.save(new FraudRule("Odd Hours",
            "Transaction between midnight-5am", "PATTERN", 0, 10));
        fraudRuleRepository.save(new FraudRule("New Customer High Value",
            "First purchase > ₹10,000", "PATTERN", 10000, 20));

        // === 5 Legitimate Transactions (will score LOW) ===
        process("Rahul Sharma", "rahul@gmail.com", 2500,
            PaymentMethod.UPI, "192.168.1.10", "India",
            "Mumbai, MH", "Mumbai, MH", "1234", -3);

        process("Priya Patel", "priya@gmail.com", 899,
            PaymentMethod.DEBIT_CARD, "103.21.5.44", "India",
            "Delhi, DL", "Delhi, DL", "5678", -2);

        process("Amit Kumar", "amit@outlook.com", 4999,
            PaymentMethod.NET_BANKING, "14.139.60.20", "India",
            "Bangalore, KA", "Bangalore, KA", null, -1);

        process("Sneha Reddy", "sneha@yahoo.com", 1200,
            PaymentMethod.WALLET, "49.37.120.5", "India",
            "Hyderabad, TS", "Hyderabad, TS", null, -12);

        process("Vikram Singh", "vikram@gmail.com", 7500,
            PaymentMethod.CREDIT_CARD, "106.51.33.18", "India",
            "Pune, MH", "Pune, MH", "9012", -6);

        // === 3 Suspicious Transactions (will score HIGH/CRITICAL) ===
        process("John Doe", "john@tempmail.com", 75000,
            PaymentMethod.CREDIT_CARD, "185.220.101.5", "Nigeria",
            "Lagos, Nigeria", "New York, USA", "4444", -2);

        process("Unknown User", "test123@fake.com", 99999,
            PaymentMethod.CREDIT_CARD, "10.0.0.1", "Unknown",
            "Unknown", "Unknown", null, -1);

        process("Alex Petrov", "alex@mail.ru", 55000,
            PaymentMethod.CREDIT_CARD, "91.234.56.78", "Russia",
            "Moscow, RU", "Delhi, IN", "3333", 0);

        // === 2 Medium Risk Transactions ===
        process("Deepak Verma", "deepak@gmail.com", 25000,
            PaymentMethod.CREDIT_CARD, "203.145.60.10", "India",
            "Chennai, TN", "Mumbai, MH", "7777", 0);

        process("Meera Joshi", "meera@gmail.com", 15000,
            PaymentMethod.UPI, "117.200.45.88", "India",
            "Kolkata, WB", "Kolkata, WB", null, -10);

        System.out.println("✅ Seeded 10 transactions + 7 fraud rules!");
    }

    // Helper: creates a transaction and runs it through the fraud engine
    private void process(String name, String email, double amount,
                         PaymentMethod method, String ip, String country,
                         String shipping, String billing, String card, int hoursAgo) {
        Transaction txn = new Transaction();
        txn.setTransactionId("TXN-" + System.currentTimeMillis()
                             + "-" + (int)(Math.random() * 9999));
        txn.setCustomerName(name);
        txn.setCustomerEmail(email);
        txn.setAmount(amount);
        txn.setPaymentMethod(method);
        txn.setIpAddress(ip);
        txn.setCountry(country);
        txn.setShippingAddress(shipping);
        txn.setBillingAddress(billing);
        txn.setCardLastFour(card);
        txn.setTransactionTime(LocalDateTime.now().plusHours(hoursAgo));
        txn.setDeviceFingerprint("FP-" + (int)(Math.random() * 99999));
        fraudEngine.analyzeTransaction(txn);
    }
}
```

---

## 9. Controller Layer

> **Concept:** Controllers receive HTTP requests and return HTML views. `@Controller` returns Thymeleaf template names. `@GetMapping` handles page loads (GET), `@PostMapping` handles form submissions (POST). `Model` passes data to templates. `RedirectAttributes` passes flash messages across redirects. `@PathVariable` extracts URL segments, `@RequestParam` extracts query/form parameters.

### 9.1 `DashboardController.java`

**File:** `src/main/java/com/frauddetection/controller/DashboardController.java`

```java
package com.frauddetection.controller;

import com.frauddetection.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;

@Controller
public class DashboardController {

    @Autowired private TransactionService transactionService;

    // GET / → Dashboard with stats, recent transactions, open alerts
    @GetMapping("/")
    public String dashboard(Model model) {
        Map<String, Object> stats = transactionService.getDashboardStats();
        model.addAttribute("stats", stats);
        model.addAttribute("recentTxns", transactionService.getAllTransactions());
        model.addAttribute("alerts", transactionService.getUnresolvedAlerts());
        return "dashboard";  // → templates/dashboard.html
    }
}
```

### 9.2 `TransactionController.java`

**File:** `src/main/java/com/frauddetection/controller/TransactionController.java`

```java
package com.frauddetection.controller;

import com.frauddetection.model.Transaction;
import com.frauddetection.model.enums.TransactionStatus;
import com.frauddetection.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/transactions")
public class TransactionController {

    @Autowired private TransactionService transactionService;

    // GET /transactions → List all transactions
    @GetMapping
    public String listAll(Model model) {
        model.addAttribute("transactions", transactionService.getAllTransactions());
        return "transactions";
    }

    // GET /transactions/flagged → Only flagged/blocked/under-review
    @GetMapping("/flagged")
    public String flagged(Model model) {
        model.addAttribute("transactions", transactionService.getFlaggedTransactions());
        model.addAttribute("pageTitle", "Flagged Transactions");
        return "transactions";
    }

    // GET /transactions/fraudulent → Only confirmed fraud
    @GetMapping("/fraudulent")
    public String fraudulent(Model model) {
        model.addAttribute("transactions", transactionService.getFraudulentTransactions());
        model.addAttribute("pageTitle", "Confirmed Fraud");
        return "transactions";
    }

    // GET /transactions/new → Show new transaction form
    @GetMapping("/new")
    public String newTransactionForm(Model model) {
        model.addAttribute("transaction", new Transaction());
        return "transaction-form";
    }

    // POST /transactions/process → Submit transaction for fraud analysis
    @PostMapping("/process")
    public String processTransaction(@ModelAttribute Transaction txn, RedirectAttributes ra) {
        Transaction result = transactionService.processTransaction(txn);
        // Show appropriate flash message based on result
        if (result.getRiskScore() >= 75) {
            ra.addFlashAttribute("danger",
                "🚨 Transaction BLOCKED! Risk Score: " + result.getRiskScore());
        } else if (result.getRiskScore() >= 50) {
            ra.addFlashAttribute("warning",
                "⚠️ Transaction FLAGGED. Risk Score: " + result.getRiskScore());
        } else {
            ra.addFlashAttribute("success",
                "✅ Transaction APPROVED. Risk Score: " + result.getRiskScore());
        }
        return "redirect:/transactions/" + result.getId();
    }

    // GET /transactions/5 → View full transaction detail
    @GetMapping("/{id}")
    public String viewTransaction(@PathVariable Long id, Model model) {
        Transaction txn = transactionService.getById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
        model.addAttribute("txn", txn);
        return "transaction-detail";
    }

    // POST /transactions/5/status → Update status (Approve/Block/Review)
    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               @RequestParam String reviewer,
                               RedirectAttributes ra) {
        transactionService.updateStatus(id, TransactionStatus.valueOf(status), reviewer);
        ra.addFlashAttribute("success", "Transaction status updated to " + status);
        return "redirect:/transactions/" + id;
    }
}
```

### 9.3 `AlertRuleController.java`

**File:** `src/main/java/com/frauddetection/controller/AlertRuleController.java`

```java
package com.frauddetection.controller;

import com.frauddetection.model.FraudRule;
import com.frauddetection.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AlertRuleController {

    @Autowired private TransactionService transactionService;

    // === Alerts ===

    // GET /alerts → View all alerts
    @GetMapping("/alerts")
    public String alerts(Model model) {
        model.addAttribute("alerts", transactionService.getAllAlerts());
        model.addAttribute("unresolvedCount",
                transactionService.getUnresolvedAlerts().size());
        return "alerts";
    }

    // POST /alerts/5/resolve → Resolve an alert
    @PostMapping("/alerts/{id}/resolve")
    public String resolveAlert(@PathVariable Long id,
                               @RequestParam String resolvedBy,
                               @RequestParam String resolution,
                               RedirectAttributes ra) {
        transactionService.resolveAlert(id, resolvedBy, resolution);
        ra.addFlashAttribute("success", "Alert resolved successfully!");
        return "redirect:/alerts";
    }

    // === Rules ===

    // GET /rules → View all rules
    @GetMapping("/rules")
    public String rules(Model model) {
        model.addAttribute("rules", transactionService.getAllRules());
        return "rules";
    }

    // GET /rules/new → New rule form
    @GetMapping("/rules/new")
    public String newRuleForm(Model model) {
        model.addAttribute("rule", new FraudRule());
        return "rule-form";
    }

    // POST /rules/save → Save new rule
    @PostMapping("/rules/save")
    public String saveRule(@ModelAttribute FraudRule rule, RedirectAttributes ra) {
        transactionService.saveRule(rule);
        ra.addFlashAttribute("success", "Rule saved successfully!");
        return "redirect:/rules";
    }

    // GET /rules/3/toggle → Enable/Disable a rule
    @GetMapping("/rules/{id}/toggle")
    public String toggleRule(@PathVariable Long id, RedirectAttributes ra) {
        FraudRule rule = transactionService.toggleRule(id);
        ra.addFlashAttribute("success",
                "Rule " + (rule.isEnabled() ? "enabled" : "disabled"));
        return "redirect:/rules";
    }

    // GET /rules/3/delete → Delete a rule
    @GetMapping("/rules/{id}/delete")
    public String deleteRule(@PathVariable Long id, RedirectAttributes ra) {
        transactionService.deleteRule(id);
        ra.addFlashAttribute("success", "Rule deleted!");
        return "redirect:/rules";
    }
}
```

**Request Flow:**
```
Browser → Controller → Service → FraudEngine → Repository → H2 Database
              ↓                                      ↑
         Model + View                           JPA/Hibernate
              ↓
    Thymeleaf renders HTML → Browser
```

---

## 10. View Layer (Thymeleaf Templates)

> **Concept:** Thymeleaf replaces `th:` attributes with dynamic data on the server before sending HTML to the browser.
> - `th:text` — set text content
> - `th:each` — loop (like for-each)
> - `th:if` — conditional rendering
> - `th:href` / `th:action` — dynamic URLs
> - `th:field` — bind form field to Java object
> - `th:classappend` — add CSS class conditionally
> - `${...}` — variable expression
> - `@{...}` — URL expression
> - `#numbers.formatDecimal(...)` — number formatting
> - `#temporals.format(...)` — date formatting

### Templates Summary

| File | URL | Purpose |
|---|---|---|
| `dashboard.html` | `/` | Stats cards, risk distribution, recent txns, open alerts |
| `transactions.html` | `/transactions` | Table of all/flagged/fraud transactions with risk meters |
| `transaction-form.html` | `/transactions/new` | Form to submit a new payment for analysis |
| `transaction-detail.html` | `/transactions/{id}` | Full detail view with risk meter, risk factors, actions |
| `alerts.html` | `/alerts` | Alert table with resolve actions (False Positive / Fraud) |
| `rules.html` | `/rules` | Rule table with enable/disable toggle and delete |
| `rule-form.html` | `/rules/new` | Form to add a new fraud detection rule |

### 10.1 `dashboard.html` — Main Dashboard

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title>Fraud Detection Dashboard</title>
    <link rel="stylesheet" th:href="@{/css/style.css}">
</head>
<body>
<nav class="navbar">
    <h1>🛡️ Fraud Detection System</h1>
    <div class="nav-links">
        <a th:href="@{/}">Dashboard</a>
        <a th:href="@{/transactions}">Transactions</a>
        <a th:href="@{/transactions/new}">+ New Txn</a>
        <a th:href="@{/alerts}">Alerts</a>
        <a th:href="@{/rules}">Rules</a>
    </div>
</nav>
<div class="container">
    <!-- 6 stat cards showing totals, fraud rate, etc. -->
    <div class="stats-grid">
        <div class="stat-card">
            <h3 th:text="${stats.totalTransactions}">0</h3>
            <p>Total Transactions</p>
        </div>
        <div class="stat-card">
            <h3 th:text="${stats.fraudulentCount}">0</h3>
            <p>Fraud Detected</p>
        </div>
        <!-- ... more stat cards for fraudRate, fraudAmount, avgRiskScore, openAlerts -->
    </div>

    <!-- Risk distribution: LOW / MEDIUM / HIGH / CRITICAL counts -->
    <!-- Recent transactions table (top 8) -->
    <!-- Open alerts table (top 5) -->
</div>
</body>
</html>
```

### 10.2 `transaction-form.html` — New Transaction Form

```html
<!-- Form fields bound to Transaction object via th:field -->
<form th:action="@{/transactions/process}" method="post" th:object="${transaction}">
    <input type="text" th:field="*{customerName}" placeholder="Rahul Sharma" required>
    <input type="email" th:field="*{customerEmail}" required>
    <input type="number" th:field="*{amount}" step="0.01" required>
    <select th:field="*{paymentMethod}">
        <option value="CREDIT_CARD">Credit Card</option>
        <option value="UPI">UPI</option>
        <!-- ... more options -->
    </select>
    <input type="text" th:field="*{ipAddress}" required>
    <select th:field="*{country}">
        <option value="India">India</option>
        <option value="Nigeria">Nigeria</option>  <!-- high risk -->
        <!-- ... -->
    </select>
    <input type="text" th:field="*{shippingAddress}">
    <input type="text" th:field="*{billingAddress}">
    <button type="submit">🔍 Analyze & Process</button>
</form>
```

### 10.3 `transaction-detail.html` — Transaction Detail + Risk Factors

```html
<!-- Risk Score Meter (visual bar) -->
<div class="risk-meter" style="height:20px;">
    <div class="risk-meter-fill"
         th:style="'width:' + ${txn.riskScore} + '%'"></div>
</div>

<!-- Transaction details in 2-column grid -->
<div class="detail-grid">
    <div class="detail-item">
        <label>Customer Name</label>
        <span th:text="${txn.customerName}">Name</span>
    </div>
    <!-- ... amount, IP, country, etc. -->
</div>

<!-- Risk Factors: each reason shown with red left border -->
<div th:each="reason : ${txn.riskReasons.split(';')}" class="risk-reason">
    <span th:text="${reason.trim()}">Reason</span>
</div>

<!-- Action buttons for analyst -->
<form th:action="@{'/transactions/' + ${txn.id} + '/status'}" method="post">
    <button name="status" value="APPROVED" class="btn btn-success">✅ Approve</button>
    <button name="status" value="BLOCKED" class="btn btn-danger">🚫 Block</button>
</form>
```

### 10.4 `alerts.html` — Fraud Alerts

```html
<!-- Alert table with resolve actions -->
<tr th:each="alert : ${alerts}">
    <td th:text="${alert.alertMessage}">Message</td>
    <td><span class="badge" th:text="${alert.alertType}">TYPE</span></td>
    <td><span th:text="${alert.severity} + '/5'">5/5</span></td>
    <td>
        <!-- Resolve buttons -->
        <form th:action="@{'/alerts/' + ${alert.id} + '/resolve'}" method="post">
            <button name="resolution" value="FALSE_POSITIVE">✅ False+</button>
            <button name="resolution" value="FRAUD_CONFIRMED">🚫 Fraud</button>
        </form>
    </td>
</tr>
```

### 10.5 `rules.html` — Fraud Rules Management

```html
<!-- Rules table with toggle and delete -->
<tr th:each="rule : ${rules}">
    <td th:text="${rule.ruleName}">Rule Name</td>
    <td><span class="badge" th:text="${rule.ruleType}">AMOUNT</span></td>
    <td th:text="'+' + ${rule.riskPoints}">+25</td>
    <td>
        <span th:if="${rule.enabled}" class="badge badge-approved">ACTIVE</span>
        <span th:if="${!rule.enabled}" class="badge badge-pending">DISABLED</span>
    </td>
    <td>
        <a th:href="@{'/rules/' + ${rule.id} + '/toggle'}">Toggle</a>
        <a th:href="@{'/rules/' + ${rule.id} + '/delete'}">Delete</a>
    </td>
</tr>
```

---

## 11. CSS Stylesheet

### `style.css`

> **Concept:** Dark-themed dashboard UI using CSS Variables for consistent colors, CSS Grid for layouts, and CSS transitions for hover effects. The `risk-meter` is a progress-bar-style element showing risk score visually.

**File:** `src/main/resources/static/css/style.css`

Key design elements:

```css
/* Dark theme color variables */
:root {
    --bg: #0f172a;           /* Dark navy background */
    --card: #1e293b;         /* Slate card background */
    --primary: #1e40af;      /* Blue for nav/buttons */
    --critical: #ef4444;     /* Red for critical risk */
    --high: #f97316;         /* Orange for high risk */
    --medium: #eab308;       /* Yellow for medium risk */
    --low: #22c55e;          /* Green for low risk */
}

/* Risk score progress bar */
.risk-meter {
    width: 100%; height: 12px;
    background: var(--border);
    border-radius: 6px;
    overflow: hidden;
}
.risk-meter-fill {
    height: 100%;
    border-radius: 6px;
    transition: width 0.5s;  /* Smooth animation */
}

/* Risk factor cards (red left border) */
.risk-reason {
    padding: 0.5rem 0.75rem;
    background: rgba(239,68,68,0.1);
    border-left: 3px solid var(--danger);
    border-radius: 0 6px 6px 0;
}

/* Color-coded badges */
.badge-low { background: rgba(34,197,94,0.2); color: var(--low); }
.badge-medium { background: rgba(234,179,8,0.2); color: var(--medium); }
.badge-high { background: rgba(249,115,22,0.2); color: var(--high); }
.badge-critical { background: rgba(239,68,68,0.2); color: var(--critical); }
```

---

## 12. Application Properties

### `application.properties`

**File:** `src/main/resources/application.properties`

```properties
spring.application.name=Payment Fraud Detection

# H2 in-memory database (data resets on restart)
spring.datasource.url=jdbc:h2:mem:frauddb
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.h2.console.enabled=true          # Access at /h2-console
spring.h2.console.path=/h2-console

# JPA / Hibernate
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=update    # Auto-create tables from entities
spring.jpa.show-sql=false               # Don't print SQL in console

# Thymeleaf
spring.thymeleaf.cache=false            # Disable cache for dev

server.port=8080
```

---

## 13. Architecture Diagram

```
┌────────────────────────────────────────────────────────────────┐
│                    BROWSER (Dark-themed UI)                     │
│  ┌──────────┐ ┌────────────┐ ┌──────────┐ ┌───────┐ ┌──────┐ │
│  │Dashboard │ │Transactions│ │  Detail   │ │Alerts │ │Rules │ │
│  └──────────┘ └────────────┘ └──────────┘ └───────┘ └──────┘ │
└───────────────────────┬────────────────────────────────────────┘
                        │ HTTP GET/POST
                        ▼
┌────────────────────────────────────────────────────────────────┐
│                 SPRING BOOT APPLICATION                        │
│                                                                │
│  ┌───────────── CONTROLLER LAYER ───────────────────────────┐ │
│  │ DashboardController  TransactionController               │ │
│  │ AlertRuleController                                      │ │
│  └────────────────────────┬─────────────────────────────────┘ │
│                           │                                    │
│  ┌───────────── SERVICE LAYER ──────────────────────────────┐ │
│  │              TransactionService                           │ │
│  │  ┌──────────────────────────────────────────────────┐    │ │
│  │  │        ⭐ FRAUD DETECTION ENGINE ⭐              │    │ │
│  │  │                                                   │    │ │
│  │  │  10 Rules → Risk Score (0-100) → Risk Level      │    │ │
│  │  │  → Auto: APPROVED / FLAGGED / BLOCKED            │    │ │
│  │  │  → Auto-generate Alerts for HIGH/CRITICAL        │    │ │
│  │  └──────────────────────────────────────────────────┘    │ │
│  └────────────────────────┬─────────────────────────────────┘ │
│                           │                                    │
│  ┌───────────── REPOSITORY LAYER ───────────────────────────┐ │
│  │ TransactionRepo  FraudAlertRepo  FraudRuleRepo           │ │
│  └────────────────────────┬─────────────────────────────────┘ │
│                           │                                    │
│  ┌───────────── DATABASE ───────────────────────────────────┐ │
│  │                H2 In-Memory Database                      │ │
│  │  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐     │ │
│  │  │ transactions │ │ fraud_alerts │ │ fraud_rules  │     │ │
│  │  └──────────────┘ └──────────────┘ └──────────────┘     │ │
│  └──────────────────────────────────────────────────────────┘ │
└────────────────────────────────────────────────────────────────┘
```

---

## 14. Reference

### All URLs

| Method | URL | Description |
|---|---|---|
| GET | `/` | Dashboard with stats & alerts |
| GET | `/transactions` | All transactions list |
| GET | `/transactions/flagged` | Flagged/blocked transactions |
| GET | `/transactions/fraudulent` | Confirmed fraud only |
| GET | `/transactions/new` | New transaction form |
| POST | `/transactions/process` | Submit & analyze transaction |
| GET | `/transactions/{id}` | Transaction detail + risk factors |
| POST | `/transactions/{id}/status` | Update status (approve/block) |
| GET | `/alerts` | All fraud alerts |
| POST | `/alerts/{id}/resolve` | Resolve alert |
| GET | `/rules` | All fraud rules |
| GET | `/rules/new` | New rule form |
| POST | `/rules/save` | Save rule |
| GET | `/rules/{id}/toggle` | Enable/disable rule |
| GET | `/rules/{id}/delete` | Delete rule |
| GET | `/h2-console` | Database console |

### Key Annotations

| Annotation | Purpose |
|---|---|
| `@SpringBootApplication` | Main class — auto-config + component scan |
| `@Entity` / `@Table` | Maps class to database table |
| `@Id` + `@GeneratedValue` | Auto-increment primary key |
| `@ManyToOne` / `@JoinColumn` | Foreign key relationship |
| `@Enumerated(EnumType.STRING)` | Store enum as string in DB |
| `@Repository` | Data access layer |
| `@Service` | Business logic layer |
| `@Controller` | HTTP request handler (returns views) |
| `@GetMapping` / `@PostMapping` | HTTP method handlers |
| `@PathVariable` | Extract from URL (`/transactions/{id}`) |
| `@RequestParam` | Extract query/form param |
| `@ModelAttribute` | Bind form data to Java object |
| `@Autowired` | Dependency injection |
| `@Transactional` | Atomic database operations |
| `@Component` | Generic Spring bean |
| `@Query` | Custom JPQL query |

---

> **GitHub:** [https://github.com/journery2versatilestability/payment-fraud-detection](https://github.com/journery2versatilestability/payment-fraud-detection)  
> **Author:** dan37376@gmail.com  
> **Built with:** Java 17 + Spring Boot 3.2.5

