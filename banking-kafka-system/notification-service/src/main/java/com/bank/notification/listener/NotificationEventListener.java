package com.bank.notification.listener;

import com.bank.common.events.NotificationEvent;
import com.bank.notification.service.NotificationSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationSender notificationSender;

    @KafkaListener(
        topics = "notification.events",
        groupId = "notification-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleNotification(@Payload NotificationEvent event, Acknowledgment acknowledgment) {
        
        log.info("Received notification event: {} for customer: {}",
            event.getNotificationId(), event.getCustomerId());

        try {
            notificationSender.sendNotification(event);
            acknowledgment.acknowledge();
            log.info("Notification sent successfully: {}", event.getNotificationId());
            
        } catch (Exception e) {
            log.error("Error sending notification: {}", event.getNotificationId(), e);
            throw e;
        }
    }
}
