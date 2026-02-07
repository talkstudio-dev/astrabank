package com.internetbank.app.handlers;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
@Slf4j
public class EmailNotificationHandler {
    private final Random random = new Random();

    public boolean sendEmail(String recipient, String subject, String body) {
        log.info("Sending email to: {}", recipient);
        log.info("Subject: {}", subject);
        log.info("Body: {}", body);

        // Simulate email sending delay
        simulateNetworkDelay();

        // Simulate 95% success rate
        boolean success = random.nextDouble() > 0.05;

        if (success) {
            log.info("Email sent successfully to: {}", recipient);
        } else {
            log.error("Failed to send email to: {}", recipient);
        }

        return success;
    }

    private void simulateNetworkDelay() {
        try {
            Thread.sleep(50 + random.nextInt(150));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
