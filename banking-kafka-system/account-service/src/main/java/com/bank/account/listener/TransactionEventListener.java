package com.bank.account.listener;

import com.bank.account.model.Account;
import com.bank.account.repository.AccountRepository;
import com.bank.common.events.TransactionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventListener {

    private final AccountRepository accountRepository;

    @KafkaListener(
        topics = "transaction.events",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handleTransactionEvent(@Payload TransactionEvent event, @Header(KafkaHeaders.RECEIVED_PARTITION) int partition, @Header(KafkaHeaders.OFFSET) long offset, Acknowledgment acknowledgment) {
        
        log.info("Received transaction event: {} from partition: {} offset: {}",
            event.getEventId(), partition, offset);

        try {
            if (event.getStatus() == TransactionEvent.TransactionStatus.INITIATED) {
                processTransaction(event);
            }
            
            // Manual acknowledgment after successful processing
            acknowledgment.acknowledge();
            log.info("Successfully processed transaction event: {}", event.getEventId());
            
        } catch (Exception e) {
            log.error("Error processing transaction event: {}", event.getEventId(), e);
            // Don't acknowledge - message will be reprocessed
            throw e;
        }
    }

    private void processTransaction(TransactionEvent event) {
        // Debit source account
        Optional<Account> sourceAccount = accountRepository.findByAccountNumber(event.getSourceAccountId());
        if (sourceAccount.isEmpty()) {
            log.error("Source account not found: {}", event.getSourceAccountId());
            throw new IllegalArgumentException("Source account not found");
        }

        // Credit destination account
        Optional<Account> destAccount = accountRepository.findByAccountNumber(event.getDestinationAccountId());
        if (destAccount.isEmpty()) {
            log.error("Destination account not found: {}", event.getDestinationAccountId());
            throw new IllegalArgumentException("Destination account not found");
        }

        Account source = sourceAccount.get();
        Account destination = destAccount.get();

        // Validate sufficient balance
        if (source.getBalance().compareTo(event.getAmount()) < 0) {
            log.error("Insufficient balance in account: {}", source.getAccountNumber());
            throw new IllegalStateException("Insufficient balance");
        }

        // Perform transfer
        source.debit(event.getAmount());
        destination.credit(event.getAmount());

        accountRepository.save(source);
        accountRepository.save(destination);

        log.info("Transfer completed: {} debited from {}, credited to {}",
            event.getAmount(), source.getAccountNumber(), destination.getAccountNumber());
    }
}
