package com.techhub.tranminhduong.order.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchangeName;

    @Value("${app.rabbitmq.queue}")
    private String queueName;

    @Value("${app.rabbitmq.routing-key}")
    private String routingKey;

    @Value("${app.rabbitmq.stock-result-queue}")
    private String stockResultQueueName;

    @Value("${app.rabbitmq.stock-reserved-routing-key}")
    private String stockReservedRoutingKey;

    @Value("${app.rabbitmq.stock-rejected-routing-key}")
    private String stockRejectedRoutingKey;

    @Bean
    public DirectExchange orderExchange() {
        return new DirectExchange(exchangeName, true, false);
    }

    @Bean
    public Queue orderNotificationQueue() {
        // durable = true để RabbitMQ lưu giữ message ngay cả khi broker khởi động lại hoặc consumer tạm dừng
        return QueueBuilder.durable(queueName).build();
    }

    @Bean
    public Binding orderNotificationBinding(Queue orderNotificationQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(orderNotificationQueue)
                .to(orderExchange)
                .with(routingKey);
    }

    @Bean
    public Queue stockResultQueue() {
        return QueueBuilder.durable(stockResultQueueName).build();
    }

    @Bean
    public Binding stockReservedBinding(Queue stockResultQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(stockResultQueue)
                .to(orderExchange)
                .with(stockReservedRoutingKey);
    }

    @Bean
    public Binding stockRejectedBinding(Queue stockResultQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(stockResultQueue)
                .to(orderExchange)
                .with(stockRejectedRoutingKey);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
