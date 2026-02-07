package com.internetbank.app.service;

import com.internetbank.app.dto.NotificationRequest;
import com.internetbank.app.dto.NotificationResponse;
import com.internetbank.app.dto.NotificationStatusResponse;
import com.internetbank.app.handlers.EmailNotificationHandler;
import com.internetbank.app.handlers.PushNotificationHandler;
import com.internetbank.app.handlers.SmsNotificationHandler;
import com.internetbank.app.model.Notification;
import com.internetbank.app.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailNotificationHandler emailHandler;
    private final SmsNotificationHandler smsHandler;
    private final PushNotificationHandler pushHandler;

    @Transactional
    public NotificationResponse sendNotification(NotificationRequest request) {
        log.info("Processing notification request - Transaction ID: {}, Recipient: {}, Channel: {}",
                request.getTransactionId(), request.getRecipient(), request.getChannel());

        // Create notification record
        Notification notification = new Notification();
        notification.setTransactionId(request.getTransactionId());
        notification.setRecipient(request.getRecipient());
        notification.setMessage(request.getMessage());
        notification.setChannel(request.getChannel().toUpperCase());
        notification.setStatus("PENDING");
        notification.setCreatedAt(LocalDateTime.now());
        notification.setNotificationId("NOTIF-" + UUID.randomUUID().toString().substring(0, 8));

        notificationRepository.save(notification);

        // Send notification through appropriate channel
        boolean sent = sendThroughChannel(notification);

        if (sent) {
            notification.setStatus("SENT");
            notification.setSentAt(LocalDateTime.now());
            notificationRepository.save(notification);

            log.info("Notification sent successfully. ID: {}", notification.getNotificationId());
            return new NotificationResponse(true, "Notification sent successfully",
                    request.getTransactionId(), notification.getNotificationId());
        } else {
            notification.setStatus("FAILED");
            notification.setErrorMessage("Failed to send through " + notification.getChannel());
            notificationRepository.save(notification);

            log.error("Notification sending failed for transaction: {}", request.getTransactionId());
            return new NotificationResponse(false, "Notification sending failed",
                    request.getTransactionId(), notification.getNotificationId());
        }
    }

    @Transactional
    public boolean confirmNotification(String transactionId) {
        log.info("Confirming notification for transaction: {}", transactionId);

        Optional<Notification> notifOpt = notificationRepository.findByTransactionId(transactionId);

        if (notifOpt.isPresent()) {
            Notification notification = notifOpt.get();
            // For notifications, confirmation is implicit after sending
            // We just log it for audit purposes
            log.info("Notification confirmed for transaction: {}. Status: {}",
                    transactionId, notification.getStatus());
            return true;
        }

        log.error("Notification not found for confirmation: {}", transactionId);
        return false;
    }

    @Transactional
    public boolean compensateNotification(String transactionId) {
        log.info("Compensating notification for transaction: {}", transactionId);

        Optional<Notification> notifOpt = notificationRepository.findByTransactionId(transactionId);

        if (notifOpt.isPresent()) {
            Notification notification = notifOpt.get();

            // Send cancellation notification to user
            Notification cancelNotif = new Notification();
            cancelNotif.setTransactionId(transactionId + "-CANCEL");
            cancelNotif.setRecipient(notification.getRecipient());
            cancelNotif.setMessage("TRANSACTION CANCELLED: Your transaction " +
                    transactionId + " has been cancelled and any charges have been reversed.");
            cancelNotif.setChannel(notification.getChannel());
            cancelNotif.setStatus("PENDING");
            cancelNotif.setCreatedAt(LocalDateTime.now());
            cancelNotif.setNotificationId("NOTIF-" + UUID.randomUUID().toString().substring(0, 8));

            notificationRepository.save(cancelNotif);

            // Send the cancellation notification
            boolean sent = sendThroughChannel(cancelNotif);

            if (sent) {
                cancelNotif.setStatus("SENT");
                cancelNotif.setSentAt(LocalDateTime.now());
                notificationRepository.save(cancelNotif);

                log.info("Cancellation notification sent successfully for transaction: {}", transactionId);
                return true;
            } else {
                cancelNotif.setStatus("FAILED");
                cancelNotif.setErrorMessage("Failed to send cancellation notification");
                notificationRepository.save(cancelNotif);

                log.error("Failed to send cancellation notification for transaction: {}", transactionId);
                return false;
            }
        }

        log.error("Original notification not found for compensation: {}", transactionId);
        return false;
    }

    public NotificationStatusResponse getNotificationStatus(String transactionId) {
        log.info("Retrieving notification status for transaction: {}", transactionId);

        Optional<Notification> notifOpt = notificationRepository.findByTransactionId(transactionId);

        if (notifOpt.isPresent()) {
            Notification notification = notifOpt.get();
            return new NotificationStatusResponse(
                    notification.getTransactionId(),
                    notification.getStatus(),
                    notification.getChannel(),
                    notification.getRecipient(),
                    notification.getCreatedAt(),
                    notification.getSentAt()
            );
        }

        return null;
    }

    private boolean sendThroughChannel(Notification notification) {
        switch (notification.getChannel()) {
            case "EMAIL":
                return emailHandler.sendEmail(
                        notification.getRecipient(),
                        "Transaction Notification",
                        notification.getMessage()
                );
            case "SMS":
                return smsHandler.sendSms(
                        notification.getRecipient(),
                        notification.getMessage()
                );
            case "PUSH":
                return pushHandler.sendPushNotification(
                        notification.getRecipient(),
                        "Transaction Update",
                        notification.getMessage()
                );
            default:
                log.error("Unknown notification channel: {}", notification.getChannel());
                return false;
        }
    }
}
