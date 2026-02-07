package com.astrabank.paymentservice.events;

import com.astrabank.paymentservice.dto.PaymentRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class PaymentEventProducer {

    private final KafkaTemplate<String, Object> kafka;

    public PaymentEventProducer(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public void publishPaymentRequested(String paymentId, PaymentRequest req) {
        Map<String, Object> event = new HashMap<>();
        event.put("paymentId", paymentId);
        event.put("fromIban", req.fromIban());
        event.put("toIban", req.toIban());
        event.put("amount", req.amount().toPlainString());
        event.put("status", "PENDING_FRAUD");

        kafka.send("payment.requested", paymentId, event);
    }

    public void publishFinalized(String paymentId, PaymentRequest req, String status) {
        Map<String, Object> event = new HashMap<>();
        event.put("paymentId", paymentId);
        event.put("fromIban", req.fromIban());
        event.put("toIban", req.toIban());
        event.put("amount", req.amount().toPlainString());
        event.put("status", status);

        kafka.send("payment.finalized", paymentId, event);
    }
}