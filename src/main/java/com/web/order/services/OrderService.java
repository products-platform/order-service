package com.web.order.services;


import com.product.dtos.order.CreateOrderRequest;
import com.product.dtos.order.OrderResponse;

public interface OrderService {

    OrderResponse createNewOrder(CreateOrderRequest request);

}
