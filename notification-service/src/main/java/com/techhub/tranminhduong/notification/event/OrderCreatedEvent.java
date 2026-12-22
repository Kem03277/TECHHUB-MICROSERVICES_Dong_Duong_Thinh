package com.techhub.tranminhduong.notification.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Sự kiện đơn hàng được tạo thành công nhận từ RabbitMQ.
 */
public record OrderCreatedEvent(
        Long orderId,
        String customerName,
        String customerEmail,
        BigDecimal totalAmount,
        LocalDateTime createdAt
) {
}
