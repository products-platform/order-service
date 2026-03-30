package com.web.order.mappers;

import com.product.dtos.InventoryRequest;
import com.product.dtos.customer.CustomerOrderResponse;
import com.product.dtos.order.CreateOrderRequest;
import com.product.dtos.order.OrderItemRequest;
import com.product.dtos.order.OrderResponse;
import com.product.dtos.product.ProductResponseDTO;
import com.product.enums.OrderStatus;
import com.web.order.models.OrderAddress;
import com.web.order.models.OrderItem;
import com.web.order.models.OrderProduct;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class OrderMapperImpl implements OrderMapper {

    @Override
    public OrderItem toOrder(CreateOrderRequest request, CustomerOrderResponse customer) {
        return OrderItem.builder()
                .customerId(request.customerId())
                .addressId(customer.addressId())
                .status(OrderStatus.CREATED)
                .build();
    }

    @Override
    public List<OrderProduct> toOrderProducts(
            List<OrderItemRequest> items,
            Map<String, ProductResponseDTO> productMap,
            OrderItem order
    ) {
        return items.stream().map(item -> {
            String key = item.productId() + "-" + item.variantId();
            ProductResponseDTO product = productMap.get(key);

            if (product == null) {
                throw new RuntimeException("Product not found: " + key);
            }

            BigDecimal total = product.price()
                    .multiply(BigDecimal.valueOf(item.quantity()));

            return OrderProduct.builder()
                    .productId(product.productId())
                    .variantId(product.variantId())
                    .productName(product.sku())
                    .variantName(product.variantName())
                    .price(product.price())
                    .quantity(item.quantity())
                    .totalPrice(total)
                    .order(order)
                    .build();
        }).toList();
    }

    @Override
    public OrderAddress toOrderAddress(CustomerOrderResponse customer, OrderItem order) {
        return OrderAddress.builder()
                .addressLine(customer.addressLine1())
                .city(customer.city())
                .state(customer.state())
                .pincode(customer.pincode())
                .country(customer.country())
                .order(order)
                .build();
    }

    @Override
    public BigDecimal calculateTotal(List<OrderProduct> items) {
        return items.stream()
                .map(OrderProduct::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public OrderResponse toResponse(OrderItem savedOrder) {
        // implement based on your response DTO
        return new OrderResponse(savedOrder.getOrderId(),
                savedOrder.getCustomerId(),
                savedOrder.getOrderAddress().getAddressLine(),
                savedOrder.getTotalAmount(),
                savedOrder.getStatus(),
                savedOrder.getCreatedAt(),
                savedOrder.getCreatedAt(),
                null);
    }

    @Override
    public List<InventoryRequest> toInventoryRequests(List<OrderItemRequest> items) {
        return items.stream()
                .map(item -> new InventoryRequest(
                        item.productId(),
                        item.variantId(),
                        item.quantity(),
                        item.locationId(),
                        item.variantName()
                ))
                .toList();
    }
}
