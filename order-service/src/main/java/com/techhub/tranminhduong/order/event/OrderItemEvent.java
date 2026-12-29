package com.techhub.tranminhduong.order.event;

public record OrderItemEvent(Long productId, Integer quantity) {
}
