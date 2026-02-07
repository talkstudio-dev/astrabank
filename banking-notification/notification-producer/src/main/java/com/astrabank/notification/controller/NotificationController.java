package com.astrabank.notification.controller;

import com.astrabank.notification.dto.NotificationMessage;
import jakarta.validation.Valid;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String emailKey;
    private final String smsKey;
    private final String pushKey;

    public NotificationController(
            RabbitTemplate rabbitTemplate,
            @Value("${notifications.exchange}") String exchange,
            @Value("${notifications.routing.email}") String emailKey,
            @Value("${notifications.routing.sms}") String smsKey,
            @Value("${notifications.routing.push}") String pushKey
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.emailKey = emailKey;
        this.smsKey = smsKey;
        this.pushKey = pushKey;
    }

    @PostMapping("/email")
    public void publishEmail(@RequestBody @Valid NotificationMessage msg) {
        rabbitTemplate.convertAndSend(exchange, emailKey, msg);
    }

    @PostMapping("/sms")
    public void publishSms(@RequestBody @Valid NotificationMessage msg) {
        rabbitTemplate.convertAndSend(exchange, smsKey, msg);
    }

    @PostMapping("/push")
    public void publishPush(@RequestBody @Valid NotificationMessage msg) {
        rabbitTemplate.convertAndSend(exchange, pushKey, msg);
    }
}
