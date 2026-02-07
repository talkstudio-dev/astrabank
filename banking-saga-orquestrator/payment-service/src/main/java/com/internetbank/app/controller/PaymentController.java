package com.internetbank.app.controller;

import com.internetbank.app.dto.PaymentRequest;
import com.internetbank.app.dto.PaymentResponse;
import com.internetbank.app.dto.PaymentStatusResponse;
import com.internetbank.app.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/process")
    public ResponseEntity<PaymentResponse> process(@RequestBody PaymentRequest request) {
        log.info("Received payment process request: {}", request);
        PaymentResponse response = paymentService.processPayment(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/confirm/{transactionId}")
    public ResponseEntity<Boolean> confirm(@PathVariable String transactionId) {
        log.info("Received confirm request for transaction: {}", transactionId);
        boolean result = paymentService.confirmPayment(transactionId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/compensate/{transactionId}")
    public ResponseEntity<Boolean> compensate(@PathVariable String transactionId) {
        log.info("Received compensate request for transaction: {}", transactionId);
        boolean result = paymentService.compensatePayment(transactionId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/status/{transactionId}")
    public ResponseEntity<PaymentStatusResponse> getStatus(@PathVariable String transactionId) {
        log.info("Received status inquiry for transaction: {}", transactionId);
        PaymentStatusResponse response = paymentService.getPaymentStatus(transactionId);

        if (response != null) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Payment Service is running on port 8082");
    }


}
