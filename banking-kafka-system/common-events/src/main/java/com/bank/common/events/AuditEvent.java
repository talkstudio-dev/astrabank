package com.bank.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditEvent {
    
    private String auditId;
    private String entityType;
    private String entityId;
    private AuditAction action;
    private String performedBy;
    private String ipAddress;
    private Map<String, Object> beforeState;
    private Map<String, Object> afterState;
    private LocalDateTime timestamp;
    private String service;
    private String transactionId;
    private boolean compliance;
    
    public enum AuditAction {
        CREATE,
        UPDATE,
        DELETE,
        READ,
        TRANSFER,
        APPROVE,
        REJECT
    }
}
