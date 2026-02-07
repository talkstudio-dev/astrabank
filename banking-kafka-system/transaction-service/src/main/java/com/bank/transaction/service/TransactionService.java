package com.bank.transaction.service;

import com.bank.common.events.AuditEvent;
import com.bank.common.events.NotificationEvent;
import com.bank.common.events.TransactionEvent;
import com.bank.transaction.dto.TransferRequest;
import com.bank.transaction.dto.TransferResponse;
import com.bank.transaction.model.Transaction;
import com.bank.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final EventPublisher eventPublisher;

    @Transactional
    public TransferResponse initiateTransfer(TransferRequest request) {
        log.info("Initiating transfer from {} to {} amount: {}",
            request.getSourceAccountId(),
            request.getDestinationAccountId(),
            request.getAmount());

        // Create transaction record
        Transaction transaction = Transaction.builder()
            .sourceAccountId(request.getSourceAccountId())
            .destinationAccountId(request.getDestinationAccountId())
            .amount(request.getAmount())
            .currency(request.getCurrency())
            .type(Transaction.TransactionType.TRANSFER)
            .status(Transaction.TransactionStatus.INITIATED)
            .description(request.getDescription())
            .initiatedBy(request.getInitiatedBy())
            .sagaId(UUID.randomUUID().toString())
            .build();

        transaction = transactionRepository.save(transaction);

        // Publish transaction event
        TransactionEvent transactionEvent = buildTransactionEvent(transaction);
        eventPublisher.publishTransactionEvent(transactionEvent);

        // Publish audit event
        AuditEvent auditEvent = buildAuditEvent(transaction);
        eventPublisher.publishAuditEvent(auditEvent);

        // Publish notification event
        NotificationEvent notificationEvent = buildNotificationEvent(transaction);
        eventPublisher.publishNotificationEvent(notificationEvent);

        log.info("Transaction initiated successfully: {}", transaction.getId());

        return TransferResponse.builder()
            .transactionId(transaction.getId())
            .status(transaction.getStatus().name())
            .message("Transfer initiated successfully")
            .timestamp(transaction.getCreatedAt())
            .build();
    }

    private TransactionEvent buildTransactionEvent(Transaction transaction) {
        return TransactionEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .transactionId(transaction.getId())
            .transactionType(TransactionEvent.TransactionType.valueOf(transaction.getType().name()))
            .status(TransactionEvent.TransactionStatus.INITIATED)
            .sourceAccountId(transaction.getSourceAccountId())
            .destinationAccountId(transaction.getDestinationAccountId())
            .amount(transaction.getAmount())
            .currency(transaction.getCurrency())
            .description(transaction.getDescription())
            .timestamp(LocalDateTime.now())
            .initiatedBy(transaction.getInitiatedBy())
            .sagaId(transaction.getSagaId())
            .correlationId(UUID.randomUUID().toString())
            .retryCount(0)
            .build();
    }

    private AuditEvent buildAuditEvent(Transaction transaction) {
        Map<String, Object> afterState = new HashMap<>();
        afterState.put("transactionId", transaction.getId());
        afterState.put("amount", transaction.getAmount());
        afterState.put("status", transaction.getStatus());

        return AuditEvent.builder()
            .auditId(UUID.randomUUID().toString())
            .entityType("TRANSACTION")
            .entityId(transaction.getId())
            .action(AuditEvent.AuditAction.CREATE)
            .performedBy(transaction.getInitiatedBy())
            .afterState(afterState)
            .timestamp(LocalDateTime.now())
            .service("TRANSACTION_SERVICE")
            .transactionId(transaction.getId())
            .compliance(true)
            .build();
    }

    private NotificationEvent buildNotificationEvent(Transaction transaction) {
        Map<String, String> templateData = new HashMap<>();
        templateData.put("amount", transaction.getAmount().toString());
        templateData.put("currency", transaction.getCurrency());
        templateData.put("destinationAccount", transaction.getDestinationAccountId());

        return NotificationEvent.builder()
            .notificationId(UUID.randomUUID().toString())
            .customerId(transaction.getSourceAccountId())
            .type(NotificationEvent.NotificationType.TRANSACTION_SUCCESS)
            .channel(NotificationEvent.NotificationChannel.EMAIL)
            .subject("Transaction Initiated")
            .message("Your transfer has been initiated successfully")
            .templateData(templateData)
            .scheduledAt(LocalDateTime.now())
            .transactionId(transaction.getId())
            .priority(NotificationEvent.Priority.HIGH)
            .build();
    }
}
