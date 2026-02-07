package com.bank.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEvent {
    
    private String notificationId;
    private String customerId;
    private NotificationType type;
    private NotificationChannel channel;
    private String recipient;
    private String subject;
    private String message;
    private Map<String, String> templateData;
    private LocalDateTime scheduledAt;
    private String transactionId;
    private Priority priority;
    
    public enum NotificationType {
        TRANSACTION_SUCCESS,
        TRANSACTION_FAILED,
        FRAUD_ALERT,
        LOW_BALANCE,
        ACCOUNT_UPDATE
    }
    
    public enum NotificationChannel {
        EMAIL,
        SMS,
        PUSH,
        IN_APP
    }
    
    public enum Priority {
        LOW,
        NORMAL,
        HIGH,
        URGENT
    }
}
