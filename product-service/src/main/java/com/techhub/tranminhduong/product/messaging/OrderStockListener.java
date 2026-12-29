package com.techhub.tranminhduong.product.messaging;

import com.techhub.tranminhduong.product.entity.ProcessedOrderEvent;
import com.techhub.tranminhduong.product.entity.Product;
import com.techhub.tranminhduong.product.event.OrderCreatedEvent;
import com.techhub.tranminhduong.product.event.OrderItemEvent;
import com.techhub.tranminhduong.product.event.StockResultEvent;
import com.techhub.tranminhduong.product.repository.ProcessedOrderEventRepository;
import com.techhub.tranminhduong.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Component
public class OrderStockListener {

    private static final Logger log = LoggerFactory.getLogger(OrderStockListener.class);

    private final ProductRepository productRepository;
    private final ProcessedOrderEventRepository processedEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final String exchangeName;
    private final String stockReservedKey;
    private final String stockRejectedKey;

    public OrderStockListener(
            ProductRepository productRepository,
            ProcessedOrderEventRepository processedEventRepository,
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.exchange}") String exchangeName,
            @Value("${app.rabbitmq.stock-reserved-routing-key}") String stockReservedKey,
            @Value("${app.rabbitmq.stock-rejected-routing-key}") String stockRejectedKey) {
        this.productRepository = productRepository;
        this.processedEventRepository = processedEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.exchangeName = exchangeName;
        this.stockReservedKey = stockReservedKey;
        this.stockRejectedKey = stockRejectedKey;
    }

    @RabbitListener(queues = "${app.rabbitmq.product-stock-queue}")
    @Transactional
    public void handleOrderCreated(OrderCreatedEvent event) {
        Long orderId = event.orderId();

        // Chống trừ kho lặp: nếu orderId đã xử lý rồi thì bỏ qua
        if (processedEventRepository.existsById(orderId)) {
            log.warn("Bỏ qua sự kiện trùng lặp cho orderId={}", orderId);
            return;
        }

        // Bước 1: Kiểm tra tất cả sản phẩm có đủ tồn kho không (chưa trừ vội)
        List<Product> foundProducts = new ArrayList<>();
        for (OrderItemEvent item : event.items()) {
            Product product = productRepository.findByIdForUpdate(item.productId()).orElse(null);

            if (product == null) {
                reject(orderId, "Không tìm thấy sản phẩm id=" + item.productId());
                return;
            }
            if (product.getStock() < item.quantity()) {
                reject(orderId, "Không đủ hàng cho sản phẩm: " + product.getName());
                return;
            }
            foundProducts.add(product);
        }

        // Bước 2: Tất cả đều đủ hàng thì mới trừ kho và đánh dấu đã xử lý
        for (int i = 0; i < event.items().size(); i++) {
            Product product = foundProducts.get(i);
            int quantity = event.items().get(i).quantity();
            product.setStock(product.getStock() - quantity);
            productRepository.save(product);
        }
        processedEventRepository.save(new ProcessedOrderEvent(orderId, "RESERVED", "Thành công"));

        // Bước 3: Báo lại cho Order Service đổi trạng thái sang CONFIRMED
        rabbitTemplate.convertAndSend(exchangeName, stockReservedKey,
                new StockResultEvent(orderId, true, "Đã giữ hàng thành công"));
        log.info("Đã trừ kho cho orderId={} -> gửi {}", orderId, stockReservedKey);
    }

    private void reject(Long orderId, String reason) {
        processedEventRepository.save(new ProcessedOrderEvent(orderId, "REJECTED", reason));
        rabbitTemplate.convertAndSend(exchangeName, stockRejectedKey,
                new StockResultEvent(orderId, false, reason));
        log.warn("Từ chối orderId={}: {} -> gửi {}", orderId, reason, stockRejectedKey);
    }
}
