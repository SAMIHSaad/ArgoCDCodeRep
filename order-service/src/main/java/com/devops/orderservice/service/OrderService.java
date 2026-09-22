package com.devops.orderservice.service;

import com.devops.orderservice.dto.CreateOrderRequest;
import com.devops.orderservice.dto.OrderResponse;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(CreateOrderRequest request);
    List<OrderResponse> getAllOrders();
    OrderResponse getOrderById(Long id);
    List<OrderResponse> getOrdersByCustomerEmail(String email);
    OrderResponse cancelOrder(Long id);
}
