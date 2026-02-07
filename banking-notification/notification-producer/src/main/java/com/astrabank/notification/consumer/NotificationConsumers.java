package com.astrabank.notification.consumer;

import com.astrabank.notification.dto.NotificationMessage;
import com.astrabank.notification.service.NotificationHandlers;
import com.rabbitmq.client.Channel;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;



//@Component
public class NotificationConsumers {

    private final ObjectMapper objectMapper;
    private final NotificationHandlers handlers;

    public NotificationConsumers(ObjectMapper objectMapper, NotificationHandlers handlers) {
        this.objectMapper = objectMapper;
        this.handlers = handlers;
    }

    @RabbitListener(queues = "${notifications.queues.email}")
    public void onEmail(Message message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag) throws Exception {
        handle(message, channel, tag, handlers::sendEmail);
    }

    @RabbitListener(queues = "${notifications.queues.sms}")
    public void onSms(Message message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag) throws Exception {
        handle(message, channel, tag, handlers::sendSms);
    }

    @RabbitListener(queues = "${notifications.queues.push}")
    public void onPush(Message message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag) throws Exception {
        handle(message, channel, tag, handlers::sendPush);
    }

    private void handle(Message message, Channel channel, long tag, HandlerFn fn) throws Exception {
        try {

            NotificationMessage payload = objectMapper.readValue(message.getBody(), NotificationMessage.class);
            fn.apply(payload);

            // success
            channel.basicAck(tag, false);

        } catch (IllegalArgumentException badData) {
            // business validation failure -> do not retry, dead-letter it
            channel.basicNack(tag, false, false);
        } catch (Exception transientFailure) {
            // transient -> requeue (or let retry do it)
            channel.basicNack(tag, false, true);
        }
    }

    @FunctionalInterface
    interface HandlerFn {
        void apply(NotificationMessage msg) throws Exception;
    }
}
