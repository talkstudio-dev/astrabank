package com.bank.transaction.service;

import com.bank.common.events.AuditEvent;
import com.bank.common.events.NotificationEvent;
import com.bank.common.events.TransactionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventPublisher {

    private final KafkaTemplate<String, TransactionEvent> transactionKafkaTemplate;
    private final KafkaTemplate<String, NotificationEvent> notificationKafkaTemplate;
    private final KafkaTemplate<String, AuditEvent> auditKafkaTemplate;

    private static final String TRANSACTION_TOPIC = "transaction.events";
    private static final String NOTIFICATION_TOPIC = "notification.events";
    private static final String AUDIT_TOPIC = "audit.events";

    public void publishTransactionEvent(TransactionEvent event) {
        String key = event.getTransactionId();
        
        CompletableFuture<SendResult<String, TransactionEvent>> future = 
            transactionKafkaTemplate.send(TRANSACTION_TOPIC, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Published transaction event: {} to partition: {} with offset: {}",
                    event.getEventId(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
            } else {
                log.error("Failed to publish transaction event: {}", event.getEventId(), ex);
            }
        });
    }

    public void publishNotificationEvent(NotificationEvent event) {
        String key = UUID.randomUUID().toString();
        
        CompletableFuture<SendResult<String, NotificationEvent>> future = 
            notificationKafkaTemplate.send(NOTIFICATION_TOPIC, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Published notification event: {}", event.getNotificationId());
            } else {
                log.error("Failed to publish notification event: {}", event.getNotificationId(), ex);
            }
        });
    }

    public void publishAuditEvent(AuditEvent event) {
        String key = event.getEntityId();
        
        CompletableFuture<SendResult<String, AuditEvent>> future = 
            auditKafkaTemplate.send(AUDIT_TOPIC, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Published audit event: {}", event.getAuditId());
            } else {
                log.error("Failed to publish audit event: {}", event.getAuditId(), ex);
            }
        });
    }
}
