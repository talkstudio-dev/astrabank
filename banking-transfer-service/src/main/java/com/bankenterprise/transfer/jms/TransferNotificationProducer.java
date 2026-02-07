package com.bankenterprise.transfer.jms;

import com.bankenterprise.transfer.dto.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessageCreator;
import org.springframework.stereotype.Component;

import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.ObjectMessage;
import javax.jms.Session;

/**
 * JMS Producer for sending transfer notifications asynchronously
 */
@Component
public class TransferNotificationProducer {
    
    private static final Logger logger = LoggerFactory.getLogger(TransferNotificationProducer.class);
    
    @Autowired
    private JmsTemplate jmsTemplate;
    
    private static final String NOTIFICATION_QUEUE = "java:/jms/queue/TransferNotificationQueue";
    
    /**
     * Send notification message to JMS queue
     */
    public void sendNotification(final NotificationMessage notification) {
        logger.info("Sending notification to queue for transfer: {}", 
            notification.getReferenceNumber());
        
        try {
            jmsTemplate.send(NOTIFICATION_QUEUE, new MessageCreator() {
                @Override
                public Message createMessage(Session session) throws JMSException {
                    ObjectMessage message = session.createObjectMessage(notification);
                    message.setStringProperty("referenceNumber", notification.getReferenceNumber());
                    message.setStringProperty("status", notification.getStatus().name());
                    message.setStringProperty("notificationType", notification.getNotificationType());
                    logger.debug("Created JMS message for notification: {}", notification);
                    return message;
                }
            });
            
            logger.info("Notification sent successfully for transfer: {}", 
                notification.getReferenceNumber());
            
        } catch (Exception e) {
            logger.error("Failed to send notification for transfer: {}", 
                notification.getReferenceNumber(), e);
            // In production, implement retry logic or dead letter queue
        }
    }
    
    /**
     * Send notification with priority
     */
    public void sendPriorityNotification(final NotificationMessage notification, final int priority) {
        logger.info("Sending priority notification (priority: {}) for transfer: {}", 
            priority, notification.getReferenceNumber());
        
        try {
            jmsTemplate.send(NOTIFICATION_QUEUE, new MessageCreator() {
                @Override
                public Message createMessage(Session session) throws JMSException {
                    ObjectMessage message = session.createObjectMessage(notification);
                    message.setStringProperty("referenceNumber", notification.getReferenceNumber());
                    message.setStringProperty("status", notification.getStatus().name());
                    message.setStringProperty("notificationType", notification.getNotificationType());
                    message.setJMSPriority(priority);
                    return message;
                }
            });
            
            logger.info("Priority notification sent successfully");
            
        } catch (Exception e) {
            logger.error("Failed to send priority notification", e);
        }
    }
}
