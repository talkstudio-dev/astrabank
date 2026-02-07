package com.astrabank.paymentservice.service;

import com.astrabank.paymentservice.client.AccountClient;
import com.astrabank.paymentservice.dto.PaymentRequest;
import com.astrabank.paymentservice.events.PaymentEventProducer;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentOrchestrator {

    private final AccountClient accountClient;
    private final PaymentEventProducer producer;

    public PaymentOrchestrator(AccountClient accountClient, PaymentEventProducer producer) {
        this.accountClient = accountClient;
        this.producer = producer;
    }

    @CircuitBreaker(name = "accountService", fallbackMethod = "fallback")
    @Retry(name = "accountService")
    public String requestPayment(PaymentRequest req) {
        // Basic validation: accounts must exist and sender must have balance
        var from = accountClient.getByIban(req.fromIban());
        var to = accountClient.getByIban(req.toIban());

        if (from.balance().compareTo(req.amount()) < 0) {
            return "REJECTED_INSUFFICIENT_FUNDS";
        }

        var paymentId = "p-" + UUID.randomUUID();
        producer.publishPaymentRequested(paymentId, req);

        // Fraud service will decide asynchronously. Client gets "PENDING".
        return paymentId;
    }

    // Fallback signature: (original args..., Throwable t)
    private String fallback(PaymentRequest req, Throwable t) {
        // In banking you typically "fail closed" or mark pending for manual review.
        return "PENDING_MANUAL_REVIEW";
    }
}