package com.internetbank.app.payment;

import com.internetbank.app.dto.PaymentRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
@Slf4j
public class PaymentGatewaySimulator {
    private final Random random = new Random();

    /**
     * Simulates external payment gateway processing
     * Returns true for 90% of requests (success rate)
     */
    public GatewayResponse processPayment(PaymentRequest request) {
        log.info("Sending payment to external gateway: {} -> {}, amount: {}",
                request.getFromAccount(), request.getToAccount(), request.getAmount());

        // Simulate network delay
        try {
            Thread.sleep(100 + random.nextInt(200));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Simulate 90% success rate
        boolean success = random.nextDouble() > 0.1;

        if (success) {
            String gatewayRef = "GW-" + System.currentTimeMillis() + "-" + random.nextInt(10000);
            log.info("Gateway approved payment. Reference: {}", gatewayRef);
            return new GatewayResponse(true, "Payment approved", gatewayRef);
        } else {
            log.warn("Gateway declined payment. Reason: Insufficient funds at gateway");
            return new GatewayResponse(false, "Gateway declined: Insufficient funds", null);
        }
    }

    /**
     * Simulates payment reversal/refund through gateway
     */
    public boolean reversePayment(String paymentReference) {
        log.info("Requesting payment reversal from gateway. Reference: {}", paymentReference);

        // Simulate network delay
        try {
            Thread.sleep(100 + random.nextInt(200));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Reversals usually succeed
        boolean success = random.nextDouble() > 0.05;

        if (success) {
            log.info("Gateway approved reversal for: {}", paymentReference);
        } else {
            log.error("Gateway failed to reverse payment: {}", paymentReference);
        }

        return success;
    }

    @Data
    @AllArgsConstructor
    public static class GatewayResponse {
        private boolean success;
        private String message;
        private String gatewayReference;
    }



}
