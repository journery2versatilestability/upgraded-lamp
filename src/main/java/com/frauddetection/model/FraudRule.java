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
    private String ruleName;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private String ruleType; // AMOUNT, VELOCITY, GEO, DEVICE, PATTERN

    private double thresholdValue;

    private int riskPoints; // points added to risk score when triggered

    private boolean enabled;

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

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public double getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(double thresholdValue) { this.thresholdValue = thresholdValue; }

    public int getRiskPoints() { return riskPoints; }
    public void setRiskPoints(int riskPoints) { this.riskPoints = riskPoints; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

