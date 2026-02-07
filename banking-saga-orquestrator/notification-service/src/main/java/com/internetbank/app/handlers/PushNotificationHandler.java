package com.internetbank.app.handlers;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
@Slf4j
public class PushNotificationHandler {

    private final Random random = new Random();

    public boolean sendPushNotification(String deviceId, String title, String body) {
        log.info("Sending push notification to device: {}", deviceId);
        log.info("Title: {}", title);
        log.info("Body: {}", body);

        // Simulate push notification delay
        simulateNetworkDelay();

        // Simulate 97% success rate (push notifications are usually reliable)
        boolean success = random.nextDouble() > 0.03;

        if (success) {
            log.info("Push notification sent successfully to device: {}", deviceId);
        } else {
            log.error("Failed to send push notification to device: {}", deviceId);
        }

        return success;
    }

    private void simulateNetworkDelay() {
        try {
            Thread.sleep(30 + random.nextInt(100));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

}
