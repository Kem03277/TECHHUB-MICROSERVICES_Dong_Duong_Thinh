package com.techhub.tranminhduong.order.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Sự kiện được phát ra khi đơn hàng được tạo ở trạng thái PENDING.
 */
public record OrderCreatedEvent(
        Long orderId,
        String customerName,
        String customerEmail,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        List<OrderItemEvent> items
) {
}
