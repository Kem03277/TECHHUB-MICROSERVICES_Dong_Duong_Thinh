package com.techhub.tranminhduong.order.messaging;

import com.techhub.tranminhduong.order.event.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OrderEventProducer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventProducer.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchangeName;
    private final String routingKey;

    public OrderEventProducer(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.exchange}") String exchangeName,
            @Value("${app.rabbitmq.routing-key}") String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchangeName = exchangeName;
        this.routingKey = routingKey;
    }

    /**
     * Gửi sự kiện OrderCreatedEvent lên RabbitMQ để các service khác xử lý bất đồng bộ.
     */
    public void sendOrderCreatedEvent(OrderCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchangeName, routingKey, event);
            log.info("Đã phát sự kiện OrderCreatedEvent cho orderId={} tới exchange={}, routingKey={}",
                    event.orderId(), exchangeName, routingKey);
        } catch (AmqpException ex) {
            log.error("Không thể gửi sự kiện OrderCreatedEvent cho orderId={}: {}",
                    event.orderId(), ex.getMessage());
        }
    }
}
