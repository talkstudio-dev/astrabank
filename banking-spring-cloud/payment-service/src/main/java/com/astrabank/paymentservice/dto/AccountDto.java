package com.astrabank.paymentservice.dto;

import java.math.BigDecimal;

public record AccountDto(Long id, String iban, BigDecimal balance) {
}
