package com.web.order.services;

import com.product.dtos.InventoryRequest;
import com.product.dtos.customer.CustomerOrderResponse;
import com.product.dtos.order.CreateOrderRequest;
import com.product.dtos.order.OrderResponse;
import com.product.dtos.order.ProductRequestItem;
import com.product.dtos.product.ProductResponseDTO;
import com.web.order.client.InventoryClient;
import com.web.order.mappers.OrderMapper;
import com.web.order.models.OrderAddress;
import com.web.order.models.OrderItem;
import com.web.order.models.OrderProduct;
import com.web.order.repos.OrderItemRepository;
import com.web.order.wrapper.CustomerClientWrapper;
import com.web.order.wrapper.InventoryClientWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final CustomerClientWrapper customerClientWrapper;
    private final ApplicationEventPublisher eventPublisher;
    private final OrderMapper orderMapper;
    private final ProductEnrichmentService productEnrichmentService;
    private final OrderItemRepository orderItemRepository;
    private final InventoryClientWrapper inventoryClientWrapper;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-yyyy")
                    .withZone(ZoneOffset.UTC);

    @Override
    @Transactional
    public OrderResponse createNewOrder(CreateOrderRequest request) {
        log.info("Creating new order for userId={}, itemsCount={}",
                request.customerId(), request.items().size());

        // 1. Fetch customer
        CustomerOrderResponse customer =
                customerClientWrapper.getCustomerById(request.customerId(), request.addressId());

        // 2. Validate + prepare batch request
        List<ProductRequestItem> productRequests = request.items().stream()
                .peek(item -> {
                    if (item.quantity() <= 0) {
                        throw new RuntimeException("Invalid quantity");
                    }
                })
                .map(item -> new ProductRequestItem(item.productId(), item.variantId()))
                .toList();

        // 3. Fetch products
        List<ProductResponseDTO> products =
                productEnrichmentService.getProductsByProductAndVariant(productRequests);

        Map<String, ProductResponseDTO> productMap = products.stream()
                .collect(Collectors.toMap(
                        p -> p.productId() + "-" + p.variantId(),
                        Function.identity()
                ));

        // ✅ 4. Reserve Inventory (NEW)
        List<InventoryRequest> inventoryRequests =
                orderMapper.toInventoryRequests(request.items());

        try {
            inventoryClientWrapper.reserveStock(inventoryRequests);
        } catch (Exception e) {
            throw new RuntimeException("Inventory reservation failed", e);
        }

        // 5. Create Order
        OrderItem order = orderMapper.toOrder(request, customer);

        // 6. Create OrderItems
        List<OrderProduct> orderItems =
                orderMapper.toOrderProducts(request.items(), productMap, order);

        // 7. Address
        OrderAddress address =
                orderMapper.toOrderAddress(customer, order);

        // 8. Total
        BigDecimal totalAmount = orderMapper.calculateTotal(orderItems);

        // 9. Attach
        order.setItems(orderItems);
        order.setOrderAddress(address);
        order.setTotalAmount(totalAmount);

        try {
            // 10. Save
            OrderItem savedOrder = orderItemRepository.save(order);

            // ✅ 11. Publish Event (Kafka) (NEW)
            //orderEventPublisher.publishOrderCreated(savedOrder);

            // 12. Return
            return orderMapper.toResponse(savedOrder);

        } catch (Exception e) {
            // ❗ IMPORTANT: rollback inventory if DB fails
            inventoryClientWrapper.releaseStock(inventoryRequests);
            throw e;
        }
    }
    /*public OrderResponse createNewOrder(CreateOrderRequest request) {
        log.info("Creating new order for userId={}, itemsCount={}",
                request.customerId(), request.items().size());

        // 1. Fetch customer
        CustomerOrderResponse customer =
                customerClientWrapper.getCustomerById(request.customerId(), request.addressId());

        // 2. Validate + prepare batch request
        List<ProductRequestItem> productRequests = request.items().stream()
                .peek(item -> {
                    if (item.quantity() <= 0) {
                        throw new RuntimeException("Invalid quantity");
                    }
                })
                .map(item -> new ProductRequestItem(item.productId(), item.variantId()))
                .toList();

        // 3. Fetch products
        List<ProductResponseDTO> products =
                productEnrichmentService.getProductsByProductAndVariant(productRequests);

        Map<String, ProductResponseDTO> productMap = products.stream()
                .collect(Collectors.toMap(
                        p -> p.productId() + "-" + p.variantId(),
                        Function.identity()
                ));

        // 4. Create Order (via mapper)
        OrderItem order = orderMapper.toOrder(request, customer);

        // 5. Create OrderItems (via mapper)
        List<OrderProduct> orderItems =
                orderMapper.toOrderProducts(request.items(), productMap, order);

        // 6. Create Address (via mapper)
        OrderAddress address =
                orderMapper.toOrderAddress(customer, order);

        // 7. Calculate total
        BigDecimal totalAmount = orderMapper.calculateTotal(orderItems);

        // 8. Attach
        order.setItems(orderItems);
        order.setOrderAddress(address);
        order.setTotalAmount(totalAmount);

        // 9. Save
        OrderItem savedOrder = orderItemRepository.save(order);

        // 10. Response
        return orderMapper.toResponse(savedOrder);
    }*/
/*
    @Override
    @Transactional
    public OrderResponse createNewOrder(CreateOrderRequest request) {

        log.info("Creating new order for userId={}, itemsCount={}",
                request.userId(), request.items().size());

        Set<Long> productIds = productEnrichmentService.getProductIds(request.items());

        log.debug("Extracted productIds for order creation: {}", productIds);

        Map<Long, ProductResponse> productMap =
                productEnrichmentService.fetchProductMap(productIds);

        log.debug("Fetched {} products from product service", productMap.size());

        OrderProduct order = OrderProduct.builder()
                .userId(request.userId())
                .customerEmail(request.customerEmail())
                .status(OrderStatus.PENDING)
                .build();

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest item : request.items()) {

            ProductResponse product = productMap.get(item.productId());

            if (product == null || !product.active()) {

                log.error("Invalid product detected. productId={}", item.productId());

                throw new RuntimeException("Invalid product: " + item.productId());
            }

            OrderItem orderItem = orderMapper.buildOrderItem(item, product, order);

            total = total.add(orderItem.getLineTotal());

            order.getItems().add(orderItem);

            log.debug("Added order item productId={}, quantity={}, lineTotal={}",
                    item.productId(), item.quantity(), orderItem.getLineTotal());
        }

        order.setTotalAmount(total);

        log.debug("Calculated total order amount: {}", total);

        order = orderProductRepository.save(order);

        log.info("Order created successfully with id={} and totalAmount={}",
                order.getId(), order.getTotalAmount());

        eventPublisher.publishEvent(
                new OrderCreatedDomainEvent(order.getId()));

        log.info("OrderCreatedDomainEvent published for orderId={}", order.getId());

        return orderMapper.toResponse(order);
    }*/


}
