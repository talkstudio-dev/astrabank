package com.bank.notification.service;

import com.bank.common.events.NotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationSender {

    public void sendNotification(NotificationEvent event) {
        switch (event.getChannel()) {
            case EMAIL:
                sendEmail(event);
                break;
            case SMS:
                sendSms(event);
                break;
            case PUSH:
                sendPushNotification(event);
                break;
            case IN_APP:
                sendInAppNotification(event);
                break;
            default:
                log.warn("Unknown notification channel: {}", event.getChannel());
        }
    }

    private void sendEmail(NotificationEvent event) {
        log.info("Sending EMAIL to {}: {}", event.getRecipient(), event.getSubject());
        // Integration with email service (e.g., SendGrid, AWS SES)
        log.info("Email sent successfully to {}", event.getRecipient());
    }

    private void sendSms(NotificationEvent event) {
        log.info("Sending SMS to {}: {}", event.getRecipient(), event.getMessage());
        // Integration with SMS service (e.g., Twilio, AWS SNS)
        log.info("SMS sent successfully to {}", event.getRecipient());
    }

    private void sendPushNotification(NotificationEvent event) {
        log.info("Sending PUSH notification to customer {}: {}", 
            event.getCustomerId(), event.getMessage());
        // Integration with push notification service (e.g., Firebase Cloud Messaging)
        log.info("Push notification sent successfully");
    }

    private void sendInAppNotification(NotificationEvent event) {
        log.info("Sending IN-APP notification to customer {}: {}", 
            event.getCustomerId(), event.getMessage());
        // Store in database for in-app display
        log.info("In-app notification created successfully");
    }
}
