package com.astrabank.controller;


import com.astrabank.dto.AccountDTO;
import com.astrabank.dto.TransferRequest;
import com.astrabank.dto.TransferResponse;
import com.astrabank.service.AccountService;
import com.astrabank.service.TransferService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * REST API for banking operations
 * Demonstrates best practices for Spring Boot REST APIs
 */
@RestController
@RequestMapping("/api/v1/banking")
@RequiredArgsConstructor
@Slf4j
public class BankingController {

    private final TransferService transferService;
    private final AccountService accountService;

    /**
     * Transfer money between accounts
     * 
     * POST /api/v1/banking/transfer
     * 
     * Request body:
     * {
     *   "fromAccountNumber": "ACC0000001",
     *   "toAccountNumber": "ACC0000002",
     *   "amount": 100.50,
     *   "description": "Payment for services",
     *   "idempotencyKey": "unique-key-123"
     * }
     */
    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
        log.info("Transfer request received: {} -> {}", 
            request.getFromAccountNumber(), 
            request.getToAccountNumber());
        
        TransferResponse response = transferService.transfer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Deposit money to account
     * 
     * POST /api/v1/banking/deposit
     */
    @PostMapping("/deposit")
    public ResponseEntity<TransferResponse> deposit(
            @RequestParam String accountNumber,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String description) {
        
        log.info("Deposit request received: {} amount: {}", accountNumber, amount);
        
        TransferResponse response = transferService.deposit(accountNumber, amount, description);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get account details (cached)
     * 
     * GET /api/v1/banking/accounts/{accountNumber}
     */
    @GetMapping("/accounts/{accountNumber}")
    public ResponseEntity<AccountDTO> getAccount(@PathVariable String accountNumber) {
        log.debug("Get account request: {}", accountNumber);
        
        AccountDTO account = accountService.getAccount(accountNumber);
        return ResponseEntity.ok(account);
    }

    /**
     * Get account with customer details (cached separately)
     * 
     * GET /api/v1/banking/accounts/{accountNumber}/with-customer
     */
    @GetMapping("/accounts/{accountNumber}/with-customer")
    public ResponseEntity<AccountDTO> getAccountWithCustomer(@PathVariable String accountNumber) {
        log.debug("Get account with customer request: {}", accountNumber);
        
        AccountDTO account = accountService.getAccountWithCustomer(accountNumber);
        return ResponseEntity.ok(account);
    }

    /**
     * Get account balance (highly cached)
     * 
     * GET /api/v1/banking/accounts/{accountNumber}/balance
     */
    @GetMapping("/accounts/{accountNumber}/balance")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String accountNumber) {
        log.debug("Get balance request: {}", accountNumber);
        
        BigDecimal balance = accountService.getBalance(accountNumber);
        return ResponseEntity.ok(new BalanceResponse(accountNumber, balance));
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Banking service is running");
    }

    @Data
    @AllArgsConstructor
    private static class BalanceResponse {
        private String accountNumber;
        private BigDecimal balance;
    }
}
