package com.bank.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudAlertEvent {
    
    private String alertId;
    private String transactionId;
    private String accountId;
    private AlertSeverity severity;
    private List<String> ruleViolations;
    private BigDecimal transactionAmount;
    private String reason;
    private LocalDateTime detectedAt;
    private Double riskScore;
    private boolean requiresManualReview;
    
    public enum AlertSeverity {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }
}
