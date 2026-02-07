package com.astrabank.accountservice.events;

import com.astrabank.accountservice.service.AccountService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class PaymentEventsConsumer {

    private final AccountService accountService;

    public PaymentEventsConsumer(AccountService accountService) {
        this.accountService = accountService;
    }

    /**
     * Expects events like:
     * { "paymentId":"p-123", "fromIban":"BR...1", "toIban":"BR...2", "amount":"10.50", "status":"APPROVED" }
     */
    @KafkaListener(topics = "payment.finalized", groupId = "account-service")
    public void onPaymentFinalized(Map<String, Object> event) {
        var status = String.valueOf(event.get("status"));
        if (!"APPROVED".equalsIgnoreCase(status)) return;

        var fromIban = String.valueOf(event.get("fromIban"));
        var toIban = String.valueOf(event.get("toIban"));
        var amount = new BigDecimal(String.valueOf(event.get("amount")));

        accountService.applyTransfer(fromIban, toIban, amount);
    }
}
