package com.bank.audit.listener;

import com.bank.audit.model.AuditLog;
import com.bank.audit.repository.AuditLogRepository;
import com.bank.common.events.AuditEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuditEventListener {

    private final AuditLogRepository auditLogRepository;

    @KafkaListener(
        topics = "audit.events",
        groupId = "audit-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handleAuditEvent( @Payload AuditEvent event, Acknowledgment acknowledgment) {
        
        log.info("Received audit event: {} for entity: {}",
            event.getAuditId(), event.getEntityId());

        try {
            AuditLog auditLog = AuditLog.builder()
                .auditId(event.getAuditId())
                .entityType(event.getEntityType())
                .entityId(event.getEntityId())
                .action(event.getAction().name())
                .performedBy(event.getPerformedBy())
                .ipAddress(event.getIpAddress())
                .beforeState(event.getBeforeState() != null ? event.getBeforeState().toString() : null)
                .afterState(event.getAfterState() != null ? event.getAfterState().toString() : null)
                .timestamp(event.getTimestamp())
                .service(event.getService())
                .transactionId(event.getTransactionId())
                .compliance(event.isCompliance())
                .build();

            auditLogRepository.save(auditLog);
            acknowledgment.acknowledge();
            
            log.info("Audit log saved successfully: {}", event.getAuditId());
            
        } catch (Exception e) {
            log.error("Error saving audit log: {}", event.getAuditId(), e);
            throw e;
        }
    }
}
