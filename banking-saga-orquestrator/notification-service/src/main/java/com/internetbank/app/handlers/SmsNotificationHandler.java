package com.internetbank.app.handlers;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
@Slf4j
public class SmsNotificationHandler {
    private final Random random = new Random();

    public boolean sendSms(String phoneNumber, String message) {
        log.info("Sending SMS to: {}", phoneNumber);
        log.info("Message: {}", message);

        // Simulate SMS gateway delay
        simulateNetworkDelay();

        // Simulate 93% success rate (SMS can be less reliable)
        boolean success = random.nextDouble() > 0.07;

        if (success) {
            log.info("SMS sent successfully to: {}", phoneNumber);
        } else {
            log.error("Failed to send SMS to: {}", phoneNumber);
        }

        return success;
    }

    private void simulateNetworkDelay() {
        try {
            Thread.sleep(100 + random.nextInt(200));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
