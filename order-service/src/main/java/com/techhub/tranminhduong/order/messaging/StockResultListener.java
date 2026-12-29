package com.techhub.tranminhduong.order.messaging;

import com.techhub.tranminhduong.order.event.StockResultEvent;
import com.techhub.tranminhduong.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class StockResultListener {

    private static final Logger log = LoggerFactory.getLogger(StockResultListener.class);

    private final OrderService orderService;

    public StockResultListener(OrderService orderService) {
        this.orderService = orderService;
    }

    // Nhận kết quả trừ kho từ Product Service và cập nhật trạng thái đơn hàng
    @RabbitListener(queues = "${app.rabbitmq.stock-result-queue}")
    public void handleStockResult(StockResultEvent event) {
        log.info("Nhận kết quả tồn kho orderId={}, reserved={}", event.orderId(), event.reserved());
        orderService.applyStockResult(event.orderId(), event.reserved(), event.reason());
    }
}
