package com.devops.orderservice.service.impl;

import com.devops.orderservice.dto.CreateOrderRequest;
import com.devops.orderservice.dto.OrderResponse;
import com.devops.orderservice.dto.ProductDto;
import com.devops.orderservice.entity.Order;
import com.devops.orderservice.entity.OrderStatus;
import com.devops.orderservice.exception.ResourceNotFoundException;
import com.devops.orderservice.repository.OrderRepository;
import com.devops.orderservice.service.OrderService;
import com.devops.orderservice.service.ProductClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;

    public OrderServiceImpl(OrderRepository orderRepository, ProductClient productClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
    }

    @Override
    public OrderResponse createOrder(CreateOrderRequest request) {
        String orderNumber = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // Check if product exists in product-service (microservice inter-communication)
        Optional<ProductDto> remoteProduct = productClient.getProductById(request.getProductId());

        String productName = request.getProductName();
        BigDecimal unitPrice = request.getUnitPrice();

        if (remoteProduct.isPresent()) {
            ProductDto prod = remoteProduct.get();
            productName = prod.getName();
            unitPrice = prod.getPrice();
        } else if (unitPrice == null) {
            // Fallback default if running in isolation without product-service
            unitPrice = BigDecimal.valueOf(50.00);
            if (productName == null || productName.isBlank()) {
                productName = "Product #" + request.getProductId();
            }
        }

        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(request.getQuantity()));

        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setProductId(request.getProductId());
        order.setProductName(productName);
        order.setQuantity(request.getQuantity());
        order.setUnitPrice(unitPrice);
        order.setTotalPrice(totalPrice);
        order.setCustomerEmail(request.getCustomerEmail());
        order.setStatus(OrderStatus.CONFIRMED);

        Order saved = orderRepository.save(order);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByCustomerEmail(String email) {
        return orderRepository.findByCustomerEmail(email)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public OrderResponse cancelOrder(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel an order that has already been delivered");
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order updated = orderRepository.save(order);
        return mapToResponse(updated);
    }

    private OrderResponse mapToResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getProductId(),
                order.getProductName(),
                order.getQuantity(),
                order.getUnitPrice(),
                order.getTotalPrice(),
                order.getCustomerEmail(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
