package com.internetbank.app.controller;

import com.internetbank.app.dto.TransferRequest;
import com.internetbank.app.dto.TransferResponse;
import com.internetbank.app.model.Step;
import com.internetbank.app.model.Transaction;
import com.internetbank.app.repository.StepRepository;
import com.internetbank.app.repository.TransactionRepository;
import com.internetbank.app.service.AppOrchestratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class AppController {

    private final AppOrchestratorService sagaOrchestrator;
    private final TransactionRepository transactionRepository;
    private final StepRepository stepRepository;

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(@RequestBody TransferRequest request) {
        TransferResponse response = sagaOrchestrator.executeTransfer(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<Transaction> getTransaction(@PathVariable String transactionId) {
        return transactionRepository.findByTransactionId(transactionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{transactionId}/steps")
    public ResponseEntity<List<Step>> getTransactionSteps(@PathVariable String transactionId) {
        List<Step> steps = stepRepository.findByTransactionIdOrderByExecutedAtDesc(transactionId);
        return ResponseEntity.ok(steps);
    }
}
