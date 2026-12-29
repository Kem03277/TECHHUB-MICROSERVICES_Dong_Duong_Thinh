package com.techhub.tranminhduong.product.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "processed_order_events")
public class ProcessedOrderEvent {

    @Id
    private Long orderId;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(length = 255)
    private String reason;

    @Column(nullable = false)
    private LocalDateTime processedAt = LocalDateTime.now();

    public ProcessedOrderEvent() {
    }

    public ProcessedOrderEvent(Long orderId, String status, String reason) {
        this.orderId = orderId;
        this.status = status;
        this.reason = reason;
        this.processedAt = LocalDateTime.now();
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }
}
