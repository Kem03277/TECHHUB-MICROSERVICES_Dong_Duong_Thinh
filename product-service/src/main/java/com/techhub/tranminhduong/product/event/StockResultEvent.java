package com.techhub.tranminhduong.product.event;

public record StockResultEvent(
        Long orderId,
        boolean reserved,
        String reason
) {
}
