package com.astrabank.fraudservice.dto;

public record FraudDecision(
        String paymentId,
        String decision,
        String reason
) {}
