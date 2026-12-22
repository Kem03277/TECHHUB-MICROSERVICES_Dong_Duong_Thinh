package com.techhub.tranminhduong.notification.messaging;

import com.techhub.tranminhduong.notification.event.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(OrderNotificationListener.class);

    @RabbitListener(queues = "${app.rabbitmq.queue}")
    public void handleOrderCreatedEvent(OrderCreatedEvent event) {
        log.info("==================================================");
        log.info("[Notification Service] Nhận sự kiện OrderCreatedEvent");
        log.info("Mã đơn hàng : {}", event.orderId());
        log.info("Khách hàng  : {}", event.customerName());
        log.info("Email       : {}", event.customerEmail());
        log.info("Tổng tiền   : {}", event.totalAmount());
        log.info("Thời gian   : {}", event.createdAt());
        log.info("=> Đang gửi email xác nhận đơn hàng tới {}...", event.customerEmail());
        log.info("==================================================");
    }
}
