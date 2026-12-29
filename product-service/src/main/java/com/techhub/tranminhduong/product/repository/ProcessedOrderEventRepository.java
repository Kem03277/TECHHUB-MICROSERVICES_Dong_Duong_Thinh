package com.techhub.tranminhduong.product.repository;

import com.techhub.tranminhduong.product.entity.ProcessedOrderEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedOrderEventRepository extends JpaRepository<ProcessedOrderEvent, Long> {
}
