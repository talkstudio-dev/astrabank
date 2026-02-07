package com.bankenterprise.transfer.jms;

import com.bankenterprise.transfer.dto.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageListener;
import javax.jms.ObjectMessage;

/**
 * JMS Consumer for processing transfer notifications asynchronously
 * This simulates sending emails, SMS, or push notifications
 */
@Component("transferNotificationListener")
public class TransferNotificationListener implements MessageListener {
    
    private static final Logger logger = LoggerFactory.getLogger(TransferNotificationListener.class);
    
    @Override
    public void onMessage(Message message) {
        try {
            if (message instanceof ObjectMessage) {
                ObjectMessage objectMessage = (ObjectMessage) message;
                NotificationMessage notification = (NotificationMessage) objectMessage.getObject();
                
                logger.info("Received notification message: {}", notification);
                
                // Process notification based on type
                processNotification(notification);
                
                // Acknowledge message
                message.acknowledge();
                
                logger.info("Successfully processed notification for transfer: {}", 
                    notification.getReferenceNumber());
                
            } else {
                logger.warn("Received non-ObjectMessage: {}", message.getClass().getName());
            }
            
        } catch (JMSException e) {
            logger.error("Error processing JMS message", e);
            // In production, implement error handling and potentially move to DLQ
        } catch (Exception e) {
            logger.error("Unexpected error processing notification", e);
        }
    }
    
    /**
     * Process notification based on type
     * In real implementation, this would integrate with email/SMS services
     */
    private void processNotification(NotificationMessage notification) {
        String notificationType = notification.getNotificationType();
        
        logger.info("Processing {} notification for reference: {}", 
            notificationType, notification.getReferenceNumber());
        
        switch (notificationType) {
            case "EMAIL":
                sendEmailNotification(notification);
                break;
            case "SMS":
                sendSmsNotification(notification);
                break;
            case "PUSH":
                sendPushNotification(notification);
                break;
            default:
                logger.warn("Unknown notification type: {}", notificationType);
        }
    }
    
    /**
     * Simulate sending email notification
     */
    private void sendEmailNotification(NotificationMessage notification) {
        logger.info("Sending EMAIL to: {}", notification.getCustomerEmail());
        logger.info("Subject: Transfer {} - Amount: {} {}", 
            notification.getStatus(), 
            notification.getAmount(), 
            notification.getCurrency());
        
        // In production: Integrate with email service (SendGrid, SES, etc.)
        String emailBody = buildEmailBody(notification);
        logger.debug("Email body: {}", emailBody);
        
        // Simulate processing delay
        simulateProcessing(100);
    }
    
    /**
     * Simulate sending SMS notification
     */
    private void sendSmsNotification(NotificationMessage notification) {
        logger.info("Sending SMS to: {}", notification.getCustomerPhone());
        
        // In production: Integrate with SMS service (Twilio, SNS, etc.)
        String smsText = String.format(
            "Transfer %s: %s %s from %s to %s. Ref: %s",
            notification.getStatus(),
            notification.getAmount(),
            notification.getCurrency(),
            notification.getFromAccountNumber(),
            notification.getToAccountNumber(),
            notification.getReferenceNumber()
        );
        logger.debug("SMS text: {}", smsText);
        
        simulateProcessing(50);
    }
    
    /**
     * Simulate sending push notification
     */
    private void sendPushNotification(NotificationMessage notification) {
        logger.info("Sending PUSH notification for account: {}", 
            notification.getFromAccountNumber());
        
        // In production: Integrate with push notification service (FCM, APNS, etc.)
        String pushMessage = String.format(
            "Transfer %s: %s %s. Ref: %s",
            notification.getStatus(),
            notification.getAmount(),
            notification.getCurrency(),
            notification.getReferenceNumber()
        );
        logger.debug("Push message: {}", pushMessage);
        
        simulateProcessing(30);
    }
    
    /**
     * Build email body
     */
    private String buildEmailBody(NotificationMessage notification) {
        StringBuilder body = new StringBuilder();
        body.append("Dear Customer,\n\n");
        body.append("Your fund transfer has been ").append(notification.getStatus()).append(".\n\n");
        body.append("Transaction Details:\n");
        body.append("Reference Number: ").append(notification.getReferenceNumber()).append("\n");
        body.append("From Account: ").append(notification.getFromAccountNumber()).append("\n");
        body.append("To Account: ").append(notification.getToAccountNumber()).append("\n");
        body.append("Amount: ").append(notification.getAmount()).append(" ");
        body.append(notification.getCurrency()).append("\n");
        body.append("Date: ").append(notification.getTimestamp()).append("\n\n");
        body.append("Thank you for banking with us.\n");
        return body.toString();
    }
    
    /**
     * Simulate processing delay
     */
    private void simulateProcessing(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
