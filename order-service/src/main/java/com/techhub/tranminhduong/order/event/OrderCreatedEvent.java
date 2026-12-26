package com.techhub.tranminhduong.order.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Sự kiện được phát ra khi đơn hàng được tạo thành công.
 */
public record OrderCreatedEvent(
        Long orderId,
        String customerName,
        String customerEmail,
        BigDecimal totalAmount,
        LocalDateTime createdAt
) {
}
