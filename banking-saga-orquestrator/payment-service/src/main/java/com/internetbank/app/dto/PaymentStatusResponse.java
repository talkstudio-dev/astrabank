package com.internetbank.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PaymentStatusResponse {
    private String transactionId;
    private String status;
    private String paymentReference;
    private BigDecimal amount;
    private LocalDateTime createdAt;
}
