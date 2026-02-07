package com.astrabank.notification.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.Map;

public record NotificationMessage(
        @NotBlank String notificationId,
        @NotBlank String userId,
        @NotBlank String channel, // email | sms | push (optional but nice)
        @NotBlank String subject,
        @NotBlank String body,
        Instant createdAt,
        Map<String, String> metadata) {
        public NotificationMessage {
            if (createdAt == null) createdAt = Instant.now();
            if (metadata == null) metadata = Map.of();
        }
}
