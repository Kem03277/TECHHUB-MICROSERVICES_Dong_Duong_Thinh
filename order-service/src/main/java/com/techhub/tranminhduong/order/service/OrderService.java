package com.techhub.tranminhduong.order.service;

import com.techhub.tranminhduong.order.client.ProductClient;
import com.techhub.tranminhduong.order.client.UserClient;
import com.techhub.tranminhduong.order.dto.CreateOrderRequest;
import com.techhub.tranminhduong.order.dto.OrderItemRequest;
import com.techhub.tranminhduong.order.dto.ProductResponse;
import com.techhub.tranminhduong.order.dto.UserResponse;
import com.techhub.tranminhduong.order.entity.Order;
import com.techhub.tranminhduong.order.entity.OrderDetail;
import com.techhub.tranminhduong.order.event.OrderCreatedEvent;
import com.techhub.tranminhduong.order.event.OrderItemEvent;
import com.techhub.tranminhduong.order.messaging.OrderEventProducer;
import com.techhub.tranminhduong.order.repository.OrderRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final UserClient userClient;
    private final OrderEventProducer orderEventProducer;

    public OrderService(
            OrderRepository orderRepository,
            ProductClient productClient,
            UserClient userClient,
            OrderEventProducer orderEventProducer) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.userClient = userClient;
        this.orderEventProducer = orderEventProducer;
    }

    // 1. Tạo đơn hàng: lưu bản sao thông tin (snapshot), đặt trạng thái PENDING, rồi gửi event RabbitMQ
    public Order createOrder(CreateOrderRequest request) {
        if (request == null || request.userId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId không được để trống");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đơn hàng phải có ít nhất 1 sản phẩm");
        }

        // Gọi User Service lấy thông tin khách hàng
        UserResponse user = getUser(request.userId());

        Order order = new Order();
        order.setUserId(user.id());
        order.setCustomerName(user.fullName());
        order.setCustomerEmail(user.email());
        order.setStatus("PENDING");

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItemEvent> itemEvents = new ArrayList<>();

        for (OrderItemRequest item : request.items()) {
            if (item == null || item.productId() == null || item.quantity() == null || item.quantity() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sản phẩm hoặc số lượng không hợp lệ");
            }

            // Gọi Product Service lấy tên và giá tại thời điểm đặt hàng (snapshot)
            ProductResponse product = getProduct(item.productId());
            BigDecimal subtotal = product.price().multiply(BigDecimal.valueOf(item.quantity()));

            OrderDetail detail = new OrderDetail();
            detail.setProductId(product.id());
            detail.setProductName(product.name());
            detail.setQuantity(item.quantity());
            detail.setUnitPrice(product.price());
            detail.setSubtotal(subtotal);
            order.addOrderDetail(detail);

            totalAmount = totalAmount.add(subtotal);
            itemEvents.add(new OrderItemEvent(product.id(), item.quantity()));
        }

        order.setTotalAmount(totalAmount);

        // Lưu vào techhub_order (commit ngay trước khi gửi event)
        Order savedOrder = orderRepository.save(order);

        // Gửi sự kiện order.created lên RabbitMQ để Product Service trừ kho bất đồng bộ
        OrderCreatedEvent event = new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getCustomerName(),
                savedOrder.getCustomerEmail(),
                savedOrder.getTotalAmount(),
                savedOrder.getCreatedAt(),
                itemEvents
        );
        orderEventProducer.sendOrderCreatedEvent(event);

        return savedOrder;
    }

    // 2. Xem danh sách đơn hàng (đọc trực tiếp từ DB riêng của Order Service)
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    // 3. Xem chi tiết đơn hàng (không cần gọi sang Product Service / User Service)
    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng id=" + id));
    }

    // 4. Cập nhật trạng thái đơn hàng khi nhận kết quả trừ kho từ Product Service
    @Transactional
    public void applyStockResult(Long orderId, boolean reserved, String reason) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("Không tìm thấy đơn hàng id={}", orderId);
            return;
        }

        // Nếu đơn đã xử lý rồi thì bỏ qua (tránh xử lý lặp)
        if ("CONFIRMED".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            return;
        }

        if (reserved) {
            order.setStatus("CONFIRMED");
            order.setCancelReason(null);
        } else {
            order.setStatus("CANCELLED");
            order.setCancelReason(reason);
        }

        orderRepository.save(order);
        log.info("Đơn hàng id={} đã cập nhật sang {}", orderId, order.getStatus());
    }

    private UserResponse getUser(Long userId) {
        try {
            return userClient.getUserById(userId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không tìm thấy user id=" + userId);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Lỗi khi gọi User Service");
        }
    }

    private ProductResponse getProduct(Long productId) {
        try {
            return productClient.getProductById(productId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không tìm thấy sản phẩm id=" + productId);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Lỗi khi gọi Product Service");
        }
    }
}
