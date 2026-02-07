package com.internetbank.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationStatusResponse {
    private String transactionId;
    private String status;
    private String channel;
    private String recipient;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;
}
