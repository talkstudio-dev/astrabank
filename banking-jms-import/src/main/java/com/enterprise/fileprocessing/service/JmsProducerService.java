package com.enterprise.fileprocessing.service;

import com.enterprise.fileprocessing.dto.FileProcessingMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for sending messages to JMS queue
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class JmsProducerService {

    private final JmsTemplate jmsTemplate;
    
    private static final String FILE_PROCESSING_QUEUE = "file.processing.queue";

    /**
     * Send file processing message to JMS queue
     */
    public void sendFileProcessingMessage(FileProcessingMessage message) {
        try {
            log.info("Sending file processing message to queue for job ID: {}", message.getJobId());
            
            jmsTemplate.convertAndSend(FILE_PROCESSING_QUEUE, message, m -> {
                m.setStringProperty("jobId", String.valueOf(message.getJobId()));
                m.setStringProperty("processingType", message.getProcessingType().name());
                return m;
            });
            
            log.info("Successfully sent message to queue for job ID: {}", message.getJobId());
        } catch (Exception e) {
            log.error("Error sending message to JMS queue for job ID: {}", 
                message.getJobId(), e);
            throw new RuntimeException("Failed to send JMS message", e);
        }
    }

    /**
     * Send priority message to front of queue
     */
    public void sendPriorityMessage(FileProcessingMessage message) {
        try {
            log.info("Sending priority file processing message for job ID: {}", 
                message.getJobId());
            
            jmsTemplate.convertAndSend(FILE_PROCESSING_QUEUE, message, m -> {
                m.setJMSPriority(9); // Highest priority
                m.setStringProperty("jobId", String.valueOf(message.getJobId()));
                m.setStringProperty("processingType", message.getProcessingType().name());
                m.setStringProperty("priority", "HIGH");
                return m;
            });
            
            log.info("Successfully sent priority message for job ID: {}", message.getJobId());
        } catch (Exception e) {
            log.error("Error sending priority message for job ID: {}", 
                message.getJobId(), e);
            throw new RuntimeException("Failed to send priority JMS message", e);
        }
    }
}
