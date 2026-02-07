package com.internetbank.app.controller;

import com.internetbank.app.dto.NotificationRequest;
import com.internetbank.app.dto.NotificationResponse;
import com.internetbank.app.dto.NotificationStatusResponse;
import com.internetbank.app.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping("/send")
    public ResponseEntity<NotificationResponse> send(@RequestBody NotificationRequest request) {
        log.info("Received notification send request: {}", request);
        NotificationResponse response = notificationService.sendNotification(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/confirm/{transactionId}")
    public ResponseEntity<Boolean> confirm(@PathVariable String transactionId) {
        log.info("Received confirm request for transaction: {}", transactionId);
        boolean result = notificationService.confirmNotification(transactionId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/compensate/{transactionId}")
    public ResponseEntity<Boolean> compensate(@PathVariable String transactionId) {
        log.info("Received compensate request for transaction: {}", transactionId);
        boolean result = notificationService.compensateNotification(transactionId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/status/{transactionId}")
    public ResponseEntity<NotificationStatusResponse> getStatus(@PathVariable String transactionId) {
        log.info("Received status inquiry for transaction: {}", transactionId);
        NotificationStatusResponse response = notificationService.getNotificationStatus(transactionId);

        if (response != null) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Notification Service is running on port 8083");
    }
}
