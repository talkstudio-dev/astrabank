package com.bank.fraud.listener;

import com.bank.common.events.FraudAlertEvent;
import com.bank.common.events.TransactionEvent;
import com.bank.fraud.service.FraudDetectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionFraudListener {

    private final FraudDetectionService fraudDetectionService;
    private final KafkaTemplate<String, FraudAlertEvent> fraudAlertKafkaTemplate;

    @KafkaListener(
        topics = "transaction.events",
        groupId = "fraud-detection-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void analyzeTransaction(@Payload TransactionEvent event, Acknowledgment acknowledgment) {
        
        log.info("Analyzing transaction for fraud: {}", event.getTransactionId());

        try {
            FraudAlertEvent fraudAlert = fraudDetectionService.analyzeTransaction(event);
            
            if (fraudAlert != null) {
                log.warn("Fraud detected for transaction: {}, severity: {}",
                    event.getTransactionId(), fraudAlert.getSeverity());
                
                fraudAlertKafkaTemplate.send("fraud.alerts", fraudAlert.getTransactionId(), fraudAlert);
            } else {
                log.info("Transaction passed fraud check: {}", event.getTransactionId());
            }
            
            acknowledgment.acknowledge();
            
        } catch (Exception e) {
            log.error("Error analyzing transaction: {}", event.getTransactionId(), e);
            throw e;
        }
    }
}
