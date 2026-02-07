package com.astrabank.paymentservice.controller;

import com.astrabank.paymentservice.dto.PaymentRequest;
import com.astrabank.paymentservice.dto.PaymentResponse;
import com.astrabank.paymentservice.service.PaymentOrchestrator;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentOrchestrator orchestrator;

    public PaymentController(PaymentOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PaymentResponse create(@RequestBody PaymentRequest request) {
        String paymentIdOrStatus = orchestrator.requestPayment(request);

        // If it looks like a paymentId, return PENDING. Otherwise return status.
        if (paymentIdOrStatus.startsWith("p-")) {
            return new PaymentResponse(paymentIdOrStatus, "PENDING");
        }
        return new PaymentResponse(null, paymentIdOrStatus);
    }
}