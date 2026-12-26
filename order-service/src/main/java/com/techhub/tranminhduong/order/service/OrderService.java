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
import com.techhub.tranminhduong.order.messaging.OrderEventProducer;
import com.techhub.tranminhduong.order.repository.OrderRepository;
import feign.FeignException;
import feign.RetryableException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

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

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        Map<Long, Integer> requestedQuantities = validateAndAggregateItems(request);

        UserResponse user = getUser(request.userId());

        List<ValidatedItem> validatedItems = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : requestedQuantities.entrySet()) {
            Long productId = entry.getKey();
            int totalQuantity = entry.getValue();

            ProductResponse product = getProduct(productId);
            if (product.stock() == null || product.stock() < totalQuantity) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Sản phẩm '" + product.name() + "' không đủ hàng. Tồn kho: "
                                + product.stock() + ", yêu cầu: " + totalQuantity);
            }

            validatedItems.add(new ValidatedItem(product, totalQuantity));
        }

        Order order = new Order();
        order.setCustomerName(user.fullName());
        order.setCustomerEmail(user.email());

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (ValidatedItem validatedItem : validatedItems) {
            ProductResponse product = validatedItem.product();
            int quantity = validatedItem.quantity();
            BigDecimal subtotal = product.price().multiply(BigDecimal.valueOf(quantity));

            OrderDetail detail = new OrderDetail();
            detail.setProductId(product.id());
            detail.setProductName(product.name());
            detail.setQuantity(quantity);
            detail.setUnitPrice(product.price());
            detail.setSubtotal(subtotal);
            order.addOrderDetail(detail);

            totalAmount = totalAmount.add(subtotal);
        }
        order.setTotalAmount(totalAmount);

        for (ValidatedItem validatedItem : validatedItems) {
            decreaseStock(validatedItem.product().id(), validatedItem.quantity());
        }

        Order savedOrder = orderRepository.save(order);

        orderEventProducer.sendOrderCreatedEvent(new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getCustomerName(),
                savedOrder.getCustomerEmail(),
                savedOrder.getTotalAmount(),
                savedOrder.getCreatedAt()
        ));

        return savedOrder;
    }

    private Map<Long, Integer> validateAndAggregateItems(CreateOrderRequest request) {
        if (request == null || request.userId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "userId không được để trống");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Đơn hàng phải có ít nhất một sản phẩm");
        }

        Map<Long, Integer> aggregated = new LinkedHashMap<>();
        for (OrderItemRequest item : request.items()) {
            if (item == null || item.productId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "productId không được để trống");
            }
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Số lượng phải lớn hơn 0");
            }
            aggregated.merge(item.productId(), item.quantity(), Integer::sum);
        }
        return aggregated;
    }

    private UserResponse getUser(Long userId) {
        try {
            return userClient.getUserById(userId);
        } catch (FeignException.NotFound exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Không tìm thấy người dùng id=" + userId);
        } catch (RetryableException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "User Service không phản hồi hoặc quá thời gian chờ");
        } catch (FeignException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Lỗi khi gọi User Service");
        }
    }

    private ProductResponse getProduct(Long productId) {
        try {
            return productClient.getProductById(productId);
        } catch (FeignException.NotFound exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Không tìm thấy sản phẩm id=" + productId);
        } catch (RetryableException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Product Service không phản hồi hoặc quá thời gian chờ");
        } catch (FeignException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Lỗi khi gọi Product Service");
        }
    }

    private void decreaseStock(Long productId, int quantity) {
        try {
            productClient.decreaseStock(productId, quantity);
        } catch (FeignException.NotFound | FeignException.BadRequest exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể cập nhật tồn kho cho sản phẩm id=" + productId);
        } catch (RetryableException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Product Service không phản hồi hoặc quá thời gian chờ");
        } catch (FeignException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Lỗi khi cập nhật tồn kho tại Product Service");
        }
    }

    private record ValidatedItem(ProductResponse product, int quantity) {
    }
}
