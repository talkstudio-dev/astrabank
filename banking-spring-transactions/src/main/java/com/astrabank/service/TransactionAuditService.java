package com.astrabank.service;


import com.astrabank.model.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Audit service that logs transaction events
 * Uses REQUIRES_NEW propagation to ensure audit logs are saved
 * even if the main transaction fails
 */
@Service
@Slf4j
public class TransactionAuditService {

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logTransactionCreated(Transaction transaction) {
        log.info("AUDIT: Transaction created - Ref: {}, Type: {}, Amount: {}",
            transaction.getTransactionReference(),
            transaction.getTransactionType(),
            transaction.getAmount());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logTransactionCompleted(Transaction transaction) {
        log.info("AUDIT: Transaction completed - Ref: {}, From: {}, To: {}, Amount: {}",
            transaction.getTransactionReference(),
            transaction.getFromAccount() != null ? transaction.getFromAccount().getAccountNumber() : "N/A",
            transaction.getToAccount() != null ? transaction.getToAccount().getAccountNumber() : "N/A",
            transaction.getAmount());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logTransactionFailed(Transaction transaction, Exception error) {
        log.error("AUDIT: Transaction failed - Ref: {}, Error: {}",
            transaction.getTransactionReference(),
            error.getMessage());
    }
}
