package com.internetbank.app.controller;

import com.internetbank.app.dto.DebitRequest;
import com.internetbank.app.dto.DebitResponse;
import com.internetbank.app.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping("/debit")
    public ResponseEntity<DebitResponse> debit(@RequestBody DebitRequest request) {
        DebitResponse response = accountService.debitAccount(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/confirm/{transactionId}")
    public ResponseEntity<Boolean> confirm(@PathVariable String transactionId) {
        boolean result = accountService.confirmTransaction(transactionId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/compensate/{transactionId}")
    public ResponseEntity<Boolean> compensate(@PathVariable String transactionId) {
        boolean result = accountService.compensateTransaction(transactionId);
        return ResponseEntity.ok(result);
    }

}
