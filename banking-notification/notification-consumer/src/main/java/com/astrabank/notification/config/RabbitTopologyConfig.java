package com.astrabank.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

//@Configuration
public class RabbitTopologyConfig {

//    @Bean
//    public TopicExchange notificationsExchange(@Value("${notifications.exchange}") String exchange) {
//        return new TopicExchange(exchange, true, false);
//    }
//
//    // Dead-letter exchange/queue (generic)
//    @Bean
//    public DirectExchange dlx() {
//        return new DirectExchange("notifications.dlx", true, false);
//    }
//
//    @Bean
//    public Queue dlq() {
//        return QueueBuilder.durable("notifications.dlq").build();
//    }
//
//    @Bean
//    public Binding dlqBinding(Queue dlq, DirectExchange dlx) {
//        return BindingBuilder.bind(dlq).to(dlx).with("dlq");
//    }
//
//    private Map<String, Object> dlxArgs() {
//        return Map.of(
//                "x-dead-letter-exchange", "notifications.dlx",
//                "x-dead-letter-routing-key", "dlq"
//        );
//    }
//
//    @Bean
//    public Queue emailQueue(@Value("${notifications.queues.email}") String q) {
//        return QueueBuilder.durable(q).withArguments(dlxArgs()).build();
//    }
//
//    @Bean
//    public Queue smsQueue(@Value("${notifications.queues.sms}") String q) {
//        return QueueBuilder.durable(q).withArguments(dlxArgs()).build();
//    }
//
//    @Bean
//    public Queue pushQueue(@Value("${notifications.queues.push}") String q) {
//        return QueueBuilder.durable(q).withArguments(dlxArgs()).build();
//    }
//
//    @Bean
//    public Binding emailBinding(Queue emailQueue, TopicExchange notificationsExchange, @Value("${notifications.routing.email}") String routingKey){
//        return BindingBuilder.bind(emailQueue).to(notificationsExchange).with(routingKey);
//    }
//
//    @Bean
//    public Binding smsBinding(
//            Queue smsQueue,
//            TopicExchange notificationsExchange,
//            @Value("${notifications.routing.sms}") String routingKey
//    ) {
//        return BindingBuilder.bind(smsQueue).to(notificationsExchange).with(routingKey);
//    }
//
//    @Bean
//    public Binding pushBinding(
//            Queue pushQueue,
//            TopicExchange notificationsExchange,
//            @Value("${notifications.routing.push}") String routingKey
//    ) {
//        return BindingBuilder.bind(pushQueue).to(notificationsExchange).with(routingKey);
//    }

}
