package com.internetbank.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationResponse {
    private boolean success;
    private String message;
    private String transactionId;
    private String notificationId;// EMAIL, SMS, PUSH
}
