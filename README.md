# 🛡️ E-Commerce Payment Fraud Detection System

A **Spring Boot** application that detects fraudulent e-commerce payment transactions in real-time using a **rule-based risk scoring engine**. Built with Java 17.

## 🚀 Features

### Dashboard (`/`)
- Total transactions, fraud count, fraud rate %, fraud amount
- Average risk score, open alerts count
- Risk distribution chart (Low / Medium / High / Critical)
- Recent transactions table with risk meters
- Open alerts panel

### Transaction Processing (`/transactions/new`)
- Submit a new payment transaction with customer details, payment method, IP, country, addresses
- **Real-time fraud analysis** via 10-rule scoring engine
- Instant result: APPROVED / FLAGGED / BLOCKED with risk score

### Fraud Detection Engine (10 Rules)
| # | Rule | Risk Points | Trigger |
|---|---|---|---|
| 1 | High Amount | +25 | Amount > ₹50,000 |
| 2 | Elevated Amount | +10 | Amount > ₹20,000 |
| 3 | High Velocity | +30 | 5+ transactions in 1 hour |
| 4 | Geographic Risk | +25 | High-risk country (Nigeria, Russia, Iran, etc.) |
| 5 | Suspicious IP | +20 | Blacklisted IP address |
| 6 | Multiple IPs | +20 | 3+ different IPs from same email in 1 hour |
| 7 | Address Mismatch | +15 | Shipping ≠ Billing address |
| 8 | Odd Hours | +10 | Transaction between midnight–5am |
| 9 | New Customer High Value | +20 | First-time customer with amount > ₹10,000 |
| 10 | Missing Card Info | +15 | Card payment without card details |

### Risk Scoring
| Score Range | Risk Level | Action |
|---|---|---|
| 0–24 | 🟢 LOW | Auto-approved |
| 25–49 | 🟡 MEDIUM | Under review |
| 50–74 | 🟠 HIGH | Flagged for review |
| 75–100 | 🔴 CRITICAL | Auto-blocked |

### Transaction Management (`/transactions`)
- View all / flagged / fraudulent transactions
- Risk score meter bar for each transaction
- Click any transaction for full detail view with risk factors

### Transaction Detail (`/transactions/{id}`)
- Full risk score meter with gradient
- All transaction details in grid layout
- Risk factors list with explanations
- Action buttons: Approve / Block / Under Review

### Fraud Alerts (`/alerts`)
- Auto-generated alerts for HIGH/CRITICAL risk transactions
- Resolve as "False Positive" or "Fraud Confirmed"
- Severity indicators (⚡ rating)

### Fraud Rules (`/rules`)
- View all 7 pre-loaded fraud detection rules
- Enable/Disable rules
- Add new custom rules
- Delete rules

## 🛠 Tech Stack

| Technology | Purpose |
|---|---|
| Java 17 | Programming Language |
| Spring Boot 3.2.5 | Backend Framework |
| Spring Data JPA / Hibernate | ORM |
| H2 Database | In-memory database |
| Thymeleaf | Server-side templates |
| HTML/CSS | Dark-themed dashboard UI |

## ▶️ How to Run

```bash
cd payment-fraud-detection
mvn spring-boot:run
```

Open: `http://localhost:8080`

## 📁 Project Structure

```
payment-fraud-detection/
├── pom.xml
├── src/main/java/com/frauddetection/
│   ├── FraudDetectionApplication.java
│   ├── model/
│   │   ├── Transaction.java
│   │   ├── FraudRule.java
│   │   ├── FraudAlert.java
│   │   └── enums/ (RiskLevel, TransactionStatus, PaymentMethod)
│   ├── repository/
│   │   ├── TransactionRepository.java
│   │   ├── FraudRuleRepository.java
│   │   └── FraudAlertRepository.java
│   ├── service/
│   │   ├── FraudDetectionEngine.java    ← Core scoring engine
│   │   ├── TransactionService.java
│   │   └── DataSeeder.java
│   └── controller/
│       ├── DashboardController.java
│       ├── TransactionController.java
│       └── AlertRuleController.java
├── src/main/resources/
│   ├── application.properties
│   ├── static/css/style.css
│   └── templates/ (7 HTML templates)
```

## 📊 Sample Data

Pre-loaded with 10 transactions (5 legit + 3 suspicious + 2 medium risk) and 7 fraud rules.

---
Built with ❤️ using Java + Spring Boot

