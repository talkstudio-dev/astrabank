package com.astrabank.fraudservice.controller;

import com.astrabank.fraudservice.dto.FraudDecision;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/fraud")
public class FraudController {

    @GetMapping("/ping")
    public String ping() {
        return "ok";
    }

    @PostMapping("/decide/{paymentId}")
    public FraudDecision decide(@PathVariable String paymentId) {
        // Stubbed; real-world calls rules engine / ML scoring.
        return new FraudDecision(paymentId, "APPROVED", "manual-endpoint");
    }
}
