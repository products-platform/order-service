package com.web.order.mappers;

import com.product.dtos.InventoryRequest;
import com.product.dtos.customer.CustomerOrderResponse;
import com.product.dtos.order.CreateOrderRequest;
import com.product.dtos.order.OrderItemRequest;
import com.product.dtos.order.OrderResponse;
import com.product.dtos.product.ProductResponseDTO;
import com.web.order.models.OrderAddress;
import com.web.order.models.OrderItem;
import com.web.order.models.OrderProduct;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface OrderMapper {

    OrderItem toOrder(CreateOrderRequest request, CustomerOrderResponse customer);

    List<OrderProduct> toOrderProducts(
            List<OrderItemRequest> items,
            Map<String, ProductResponseDTO> productMap,
            OrderItem order
    );

    OrderAddress toOrderAddress(CustomerOrderResponse customer, OrderItem order);

    BigDecimal calculateTotal(List<OrderProduct> items);

    OrderResponse toResponse(OrderItem order);

    List<InventoryRequest> toInventoryRequests(List<OrderItemRequest> items);
}
