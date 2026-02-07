package com.internetbank.app.service;

import com.internetbank.app.dto.TransferRequest;
import com.internetbank.app.dto.TransferResponse;
import com.internetbank.app.model.Step;
import com.internetbank.app.model.Transaction;
import com.internetbank.app.repository.StepRepository;
import com.internetbank.app.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppOrchestratorService {

    private final TransactionRepository transactionRepository;
    private final StepRepository stepRepository;
    private final WebClient.Builder webClientBuilder;

    private static final String ACCOUNT_SERVICE = "http://localhost:8081";
    private static final String PAYMENT_SERVICE = "http://localhost:8082";
    private static final String NOTIFICATION_SERVICE = "http://localhost:8083";


    public TransferResponse executeTransfer(TransferRequest request) {

        String transactionId = UUID.randomUUID().toString();

        // Create SAGA transaction
        Transaction transaction = new Transaction();
        transaction.setTransactionId(transactionId);
        transaction.setFromAccount(request.getFromAccount());
        transaction.setToAccount(request.getToAccount());
        transaction.setAmount(request.getAmount());
        transaction.setStatus("STARTED");
        transaction.setCreatedAt(LocalDateTime.now());

        transactionRepository.save(transaction);

        try {
            // Step 1: Debit Account
            transaction.setCurrentStep("DEBIT_ACCOUNT");
            transactionRepository.save(transaction);

            boolean debitSuccess = executeDebitAccount(transactionId, request.getFromAccount(), request.getAmount());

            if (!debitSuccess) {
                transaction.setStatus("FAILED");
                transactionRepository.save(transaction);
                return new TransferResponse(false, "Debit failed", transactionId);
            }

            // Step 2: Process Payment
            transaction.setCurrentStep("PROCESS_PAYMENT");
            transactionRepository.save(transaction);

            boolean paymentSuccess = executeProcessPayment(transactionId, request.getFromAccount(), request.getToAccount(), request.getAmount());

            if (!paymentSuccess) {
                // Compensate: Refund account
                compensateDebitAccount(transactionId);
                transaction.setStatus("COMPENSATED");
                transactionRepository.save(transaction);
                return new TransferResponse(false, "Payment failed, transaction rolled back",
                        transactionId);
            }

            // Step 3: Send Notification
            transaction.setCurrentStep("SEND_NOTIFICATION");
            transactionRepository.save(transaction);

            boolean notificationSuccess = executeSendNotification(transactionId, request.getRecipientEmail(),"Transfer of $" + request.getAmount() + " completed successfully");

            if (!notificationSuccess) {
                // Compensate: Reverse payment and refund account
                compensateProcessPayment(transactionId);
                compensateDebitAccount(transactionId);
                transaction.setStatus("COMPENSATED");
                transactionRepository.save(transaction);
                return new TransferResponse(false,
                        "Notification failed, transaction rolled back", transactionId);
            }

            // All steps successful - Confirm all
            confirmDebitAccount(transactionId);
            confirmProcessPayment(transactionId);
            confirmNotification(transactionId);

            transaction.setStatus("COMPLETED");
            transaction.setCompletedAt(LocalDateTime.now());
            transactionRepository.save(transaction);

            return new TransferResponse(true, "Transfer completed successfully",
                    transactionId);

        } catch (Exception e) {
            // Compensate all completed steps
            compensateTransaction(transactionId, transaction.getCurrentStep());
            transaction.setStatus("FAILED");
            transactionRepository.save(transaction);
            return new TransferResponse(false, "Transfer failed: " + e.getMessage(),
                    transactionId);
        }
    }

    private boolean executeDebitAccount(String txnId, String account, BigDecimal amount) {
        try {

            Map<String, Object> request = new HashMap<>();
            request.put("accountNumber", account);
            request.put("amount", amount);
            request.put("transactionId", txnId);

            Map response = webClientBuilder.build()
                    .post()
                    .uri(ACCOUNT_SERVICE + "/api/accounts/debit")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            saveSagaStep(txnId, "DEBIT_ACCOUNT", "COMPLETED", response.toString());
            return (Boolean) response.get("success");
        } catch (Exception e) {
            saveSagaStep(txnId, "DEBIT_ACCOUNT", "FAILED", e.getMessage());
            return false;
        }
    }

    private boolean executeProcessPayment(String txnId, String from, String to, BigDecimal amount) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("fromAccount", from);
            request.put("toAccount", to);
            request.put("amount", amount);
            request.put("transactionId", txnId);

            Map response = webClientBuilder.build()
                    .post()
                    .uri(PAYMENT_SERVICE + "/api/payments/process")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            saveSagaStep(txnId, "PROCESS_PAYMENT", "COMPLETED", response.toString());
            return (Boolean) response.get("success");
        } catch (Exception e) {
            saveSagaStep(txnId, "PROCESS_PAYMENT", "FAILED", e.getMessage());
            return false;
        }
    }

    private boolean executeSendNotification(String txnId, String recipient, String message) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("transactionId", txnId);
            request.put("recipient", recipient);
            request.put("message", message);
            request.put("channel", "EMAIL");

            Map response = webClientBuilder.build()
                    .post()
                    .uri(NOTIFICATION_SERVICE + "/api/notifications/send")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            saveSagaStep(txnId, "SEND_NOTIFICATION", "COMPLETED", response.toString());
            return (Boolean) response.get("success");
        } catch (Exception e) {
            saveSagaStep(txnId, "SEND_NOTIFICATION", "FAILED", e.getMessage());
            return false;
        }
    }

    private void compensateDebitAccount(String txnId) {
        try {
            webClientBuilder.build()
                    .post()
                    .uri(ACCOUNT_SERVICE + "/api/accounts/compensate/" + txnId)
                    .retrieve()
                    .bodyToMono(Boolean.class)
                    .block();
            saveSagaStep(txnId, "COMPENSATE_DEBIT", "COMPENSATED", "Account refunded");
        } catch (Exception e) {
            saveSagaStep(txnId, "COMPENSATE_DEBIT", "FAILED", e.getMessage());
        }
    }

    private void compensateProcessPayment(String txnId) {
        try {
            webClientBuilder.build()
                    .post()
                    .uri(PAYMENT_SERVICE + "/api/payments/compensate/" + txnId)
                    .retrieve()
                    .bodyToMono(Boolean.class)
                    .block();
            saveSagaStep(txnId, "COMPENSATE_PAYMENT", "COMPENSATED", "Payment reversed");
        } catch (Exception e) {
            saveSagaStep(txnId, "COMPENSATE_PAYMENT", "FAILED", e.getMessage());
        }
    }

    private void confirmDebitAccount(String txnId) {
        webClientBuilder.build()
                .post()
                .uri(ACCOUNT_SERVICE + "/api/accounts/confirm/" + txnId)
                .retrieve()
                .bodyToMono(Boolean.class)
                .block();
    }

    private void confirmProcessPayment(String txnId) {
        webClientBuilder.build()
                .post()
                .uri(PAYMENT_SERVICE + "/api/payments/confirm/" + txnId)
                .retrieve()
                .bodyToMono(Boolean.class)
                .block();
    }

    private void confirmNotification(String txnId) {
        webClientBuilder.build()
                .post()
                .uri(NOTIFICATION_SERVICE + "/api/notifications/confirm/" + txnId)
                .retrieve()
                .bodyToMono(Boolean.class)
                .block();
    }

    private void compensateTransaction(String txnId, String currentStep) {
        if (currentStep.equals("SEND_NOTIFICATION") ||
                currentStep.equals("PROCESS_PAYMENT")) {
            compensateProcessPayment(txnId);
            compensateDebitAccount(txnId);
        } else if (currentStep.equals("DEBIT_ACCOUNT")) {
            compensateDebitAccount(txnId);
        }
    }

    private void saveSagaStep(String txnId, String stepName,
                              String status, String response) {
        Step step = new Step();
        step.setTransactionId(txnId);
        step.setStepName(stepName);
        step.setStatus(status);
        step.setResponse(response);
        step.setExecutedAt(LocalDateTime.now());
        stepRepository.save(step);
    }


}
