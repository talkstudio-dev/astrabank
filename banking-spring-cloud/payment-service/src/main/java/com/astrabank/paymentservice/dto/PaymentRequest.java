package com.astrabank.paymentservice.dto;

import java.math.BigDecimal;

public record PaymentRequest(String fromIban,
                             String toIban,
                             BigDecimal amount) {
}
