package com.astrabank.notification.service;

import com.astrabank.notification.dto.NotificationMessage;
import org.springframework.stereotype.Service;

@Service
public class NotificationHandlers {

    public void sendEmail(NotificationMessage msg) {
        // TODO integrate SES/SendGrid/SMTP
        validate(msg);
        System.out.println("[EMAIL] to user=" + msg.userId() + " subject=" + msg.subject());
    }

    public void sendSms(NotificationMessage msg) {
        // TODO integrate Twilio/SNS
        validate(msg);
        System.out.println("[SMS] to user=" + msg.userId() + " body=" + msg.body());
    }

    public void sendPush(NotificationMessage msg) {
        // TODO integrate FCM/APNS
        validate(msg);
        System.out.println("[PUSH] to user=" + msg.userId() + " body=" + msg.body());
    }

    private void validate(NotificationMessage msg) {
        if (msg.notificationId() == null || msg.notificationId().isBlank()) {
            throw new IllegalArgumentException("notificationId is required");
        }
        if (msg.userId() == null || msg.userId().isBlank()) {
            throw new IllegalArgumentException("userId is required");
        }
    }
}