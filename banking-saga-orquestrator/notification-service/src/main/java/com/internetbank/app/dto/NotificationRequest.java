package com.internetbank.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationRequest {
    private String transactionId;
    private String recipient;
    private String message;
    private String channel; // EMAIL, SMS, PUSH
}
