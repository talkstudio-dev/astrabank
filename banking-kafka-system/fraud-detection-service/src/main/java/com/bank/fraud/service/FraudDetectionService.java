package com.bank.fraud.service;

import com.bank.common.events.FraudAlertEvent;
import com.bank.common.events.TransactionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class FraudDetectionService {

    private static final BigDecimal HIGH_AMOUNT_THRESHOLD = new BigDecimal("10000.00");
    private static final BigDecimal CRITICAL_AMOUNT_THRESHOLD = new BigDecimal("50000.00");

    public FraudAlertEvent analyzeTransaction(TransactionEvent event) {
        List<String> violations = new ArrayList<>();
        double riskScore = 0.0;

        // Rule 1: High amount transaction
        if (event.getAmount().compareTo(HIGH_AMOUNT_THRESHOLD) > 0) {
            violations.add("HIGH_AMOUNT_TRANSACTION");
            riskScore += 0.4;
        }

        // Rule 2: Critical amount transaction
        if (event.getAmount().compareTo(CRITICAL_AMOUNT_THRESHOLD) > 0) {
            violations.add("CRITICAL_AMOUNT_TRANSACTION");
            riskScore += 0.5;
        }

        // Rule 3: Same source and destination (placeholder for more complex rules)
        if (event.getSourceAccountId().equals(event.getDestinationAccountId())) {
            violations.add("SAME_ACCOUNT_TRANSFER");
            riskScore += 0.3;
        }

        // If no violations, return null
        if (violations.isEmpty()) {
            return null;
        }

        // Determine severity based on risk score
        FraudAlertEvent.AlertSeverity severity = determineSeverity(riskScore);
        
        return FraudAlertEvent.builder()
            .alertId(UUID.randomUUID().toString())
            .transactionId(event.getTransactionId())
            .accountId(event.getSourceAccountId())
            .severity(severity)
            .ruleViolations(violations)
            .transactionAmount(event.getAmount())
            .reason(buildReason(violations))
            .detectedAt(LocalDateTime.now())
            .riskScore(riskScore)
            .requiresManualReview(riskScore >= 0.7)
            .build();
    }

    private FraudAlertEvent.AlertSeverity determineSeverity(double riskScore) {
        if (riskScore >= 0.8) {
            return FraudAlertEvent.AlertSeverity.CRITICAL;
        } else if (riskScore >= 0.6) {
            return FraudAlertEvent.AlertSeverity.HIGH;
        } else if (riskScore >= 0.4) {
            return FraudAlertEvent.AlertSeverity.MEDIUM;
        } else {
            return FraudAlertEvent.AlertSeverity.LOW;
        }
    }

    private String buildReason(List<String> violations) {
        return "Potential fraud detected: " + String.join(", ", violations);
    }
}
