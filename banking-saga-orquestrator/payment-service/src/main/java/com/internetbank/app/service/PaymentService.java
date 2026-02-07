package com.internetbank.app.service;

import com.internetbank.app.dto.PaymentRequest;
import com.internetbank.app.dto.PaymentResponse;
import com.internetbank.app.dto.PaymentStatusResponse;
import com.internetbank.app.model.Payment;
import com.internetbank.app.payment.PaymentGatewaySimulator;
import com.internetbank.app.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentGatewaySimulator gatewaySimulator;

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment request - Transaction ID: {}, From: {}, To: {}, Amount: {}",
                request.getTransactionId(), request.getFromAccount(),
                request.getToAccount(), request.getAmount());

        // Create payment record
        Payment payment = new Payment();
        payment.setTransactionId(request.getTransactionId());
        payment.setFromAccount(request.getFromAccount());
        payment.setToAccount(request.getToAccount());
        payment.setAmount(request.getAmount());
        payment.setStatus("PENDING");
        payment.setCreatedAt(LocalDateTime.now());
        payment.setPaymentReference("PAY-" + System.currentTimeMillis());

        paymentRepository.save(payment);

        // Process through external payment gateway
        PaymentGatewaySimulator.GatewayResponse gatewayResponse =
                gatewaySimulator.processPayment(request);

        payment.setGatewayResponse(gatewayResponse.getMessage());

        if (gatewayResponse.isSuccess()) {
            // Update payment reference with gateway reference
            if (gatewayResponse.getGatewayReference() != null) {
                payment.setPaymentReference(gatewayResponse.getGatewayReference());
            }

            log.info("Payment processed successfully. Reference: {}", payment.getPaymentReference());
            paymentRepository.save(payment);

            return new PaymentResponse(true, "Payment processed successfully",
                    request.getTransactionId(), payment.getPaymentReference());
        } else {
            payment.setStatus("FAILED");
            paymentRepository.save(payment);

            log.error("Payment processing failed: {}", gatewayResponse.getMessage());
            return new PaymentResponse(false, "Payment gateway failed: " + gatewayResponse.getMessage(),
                    request.getTransactionId(), payment.getPaymentReference());
        }
    }

    @Transactional
    public boolean confirmPayment(String transactionId) {
        log.info("Confirming payment for transaction: {}", transactionId);

        Optional<Payment> paymentOpt = paymentRepository.findByTransactionId(transactionId);

        if (paymentOpt.isPresent()) {
            Payment payment = paymentOpt.get();
            payment.setStatus("COMPLETED");
            paymentRepository.save(payment);

            log.info("Payment confirmed successfully. Reference: {}", payment.getPaymentReference());
            return true;
        }

        log.error("Payment not found for confirmation: {}", transactionId);
        return false;
    }

    @Transactional
    public boolean compensatePayment(String transactionId) {
        log.info("Compensating payment for transaction: {}", transactionId);

        Optional<Payment> paymentOpt = paymentRepository.findByTransactionId(transactionId);

        if (paymentOpt.isPresent()) {
            Payment payment = paymentOpt.get();

            // Attempt to reverse payment through gateway
            boolean reversalSuccess = gatewaySimulator.reversePayment(payment.getPaymentReference());

            if (reversalSuccess) {
                payment.setStatus("CANCELLED");
                payment.setGatewayResponse("Payment reversed successfully");
                paymentRepository.save(payment);

                log.info("Payment compensated successfully. Reference: {}", payment.getPaymentReference());
                return true;
            } else {
                log.error("Failed to compensate payment. Manual intervention may be required.");
                payment.setGatewayResponse("Reversal failed - manual intervention required");
                paymentRepository.save(payment);
                return false;
            }
        }

        log.error("Payment not found for compensation: {}", transactionId);
        return false;
    }

    public PaymentStatusResponse getPaymentStatus(String transactionId) {
        log.info("Retrieving payment status for transaction: {}", transactionId);

        Optional<Payment> paymentOpt = paymentRepository.findByTransactionId(transactionId);

        if (paymentOpt.isPresent()) {
            Payment payment = paymentOpt.get();
            return new PaymentStatusResponse(
                    payment.getTransactionId(),
                    payment.getStatus(),
                    payment.getPaymentReference(),
                    payment.getAmount(),
                    payment.getCreatedAt()
            );
        }

        return null;
    }

}
