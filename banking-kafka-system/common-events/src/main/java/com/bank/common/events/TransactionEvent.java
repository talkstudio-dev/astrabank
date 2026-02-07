package com.bank.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionEvent {
    
    private String eventId;
    private String transactionId;
    private TransactionType transactionType;
    private TransactionStatus status;
    private String sourceAccountId;
    private String destinationAccountId;
    private BigDecimal amount;
    private String currency;
    private String description;
    private LocalDateTime timestamp;
    private String initiatedBy;
    
    // Metadata
    private String correlationId;
    private String sagaId;
    private Integer retryCount;
    
    public enum TransactionType {
        TRANSFER,
        DEPOSIT,
        WITHDRAWAL,
        PAYMENT
    }
    
    public enum TransactionStatus {
        INITIATED,
        VALIDATED,
        PROCESSING,
        COMPLETED,
        FAILED,
        REVERSED
    }
}
