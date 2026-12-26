package com.techhub.tranminhduong.order.repository;

import com.techhub.tranminhduong.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
