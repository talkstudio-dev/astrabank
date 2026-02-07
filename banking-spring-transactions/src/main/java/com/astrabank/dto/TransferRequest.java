package com.astrabank.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferRequest {

    @NotBlank(message = "Source account number is required")
    @Pattern(regexp = "ACC\\d{7}", message = "Invalid account number format")
    private String fromAccountNumber;

    @NotBlank(message = "Destination account number is required")
    @Pattern(regexp = "ACC\\d{7}", message = "Invalid account number format")
    private String toAccountNumber;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @Digits(integer = 15, fraction = 4, message = "Invalid amount format")
    private BigDecimal amount;

    @Size(max = 500, message = "Description too long")
    private String description;

    /**
     * Idempotency key to prevent duplicate transactions
     * Client should generate and include this for safe retries
     */
    private String idempotencyKey;
}
