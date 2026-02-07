package com.astrabank.fraudservice.events;

import java.util.HashMap;

@Component
public class PaymentRequestedConsumer {

    private final KafkaTemplate<String, Object> kafka;
    private final Random random = new Random();

    public PaymentRequestedConsumer(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = "payment.requested", groupId = "fraud-service")
    public void onPaymentRequested(Map<String, Object> event) {
        String paymentId = String.valueOf(event.get("paymentId"));
        BigDecimal amount = new BigDecimal(String.valueOf(event.get("amount")));

        // Toy rule: high amount -> higher chance reject
        boolean approved = amount.compareTo(new BigDecimal("1000")) < 0 && random.nextInt(10) != 0;

        Map<String, Object> finalized = new HashMap<>(event);
        finalized.put("status", approved ? "APPROVED" : "REJECTED_FRAUD");

        kafka.send("payment.finalized", paymentId, finalized);
    }
}
