package com.example.banking.jms;

import com.example.banking.model.TransferAudit;

import javax.ejb.MessageDriven;
import javax.jms.Message;
import javax.jms.MessageListener;
import javax.jms.ObjectMessage;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

@MessageDriven(activationConfig = {
        @javax.ejb.ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = "java:/jms/queue/TransferAuditQueue"),
        @javax.ejb.ActivationConfigProperty(propertyName = "destinationType", propertyValue = "javax.jms.Queue")
})
public class TransferAuditConsumer implements MessageListener {
    @PersistenceContext(unitName = "bankingPU")
    private EntityManager entityManager;

    @Override
    public void onMessage(Message message) {
        if (!(message instanceof ObjectMessage)) {
            return;
        }
        try {
            Object payload = ((ObjectMessage) message).getObject();
            if (!(payload instanceof TransferAuditMessage)) {
                return;
            }
            TransferAuditMessage auditMessage = (TransferAuditMessage) payload;
            TransferAudit audit = new TransferAudit();
            audit.setTransferId(auditMessage.getTransferId());
            audit.setFromAccountId(auditMessage.getFromAccountId());
            audit.setToAccountId(auditMessage.getToAccountId());
            audit.setAmount(auditMessage.getAmount());
            audit.setCreatedAt(auditMessage.getCreatedAt());
            entityManager.persist(audit);
        } catch (Exception ignored) {
            // Let the container handle redelivery if needed.
            throw new RuntimeException("Failed to consume transfer audit message", ignored);
        }
    }
}
