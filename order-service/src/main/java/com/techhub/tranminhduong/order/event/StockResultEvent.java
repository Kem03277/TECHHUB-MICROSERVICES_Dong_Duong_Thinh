package com.techhub.tranminhduong.order.event;

public record StockResultEvent(
        Long orderId,
        boolean reserved,
        String reason
) {
}
