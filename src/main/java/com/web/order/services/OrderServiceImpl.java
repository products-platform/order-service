package com.web.order.services;

import com.product.dtos.*;
import com.product.dtos.customer.CustomerOrderResponse;
import com.product.dtos.order.CreateOrderRequest;
import com.product.dtos.order.OrderItemRequest;
import com.product.dtos.order.OrderResponse;
import com.product.dtos.order.ProductRequestItem;
import com.product.dtos.product.ProductResponseDTO;
import com.product.enums.OrderStatus;
import com.web.order.mappers.OrderMapper;
import com.web.order.models.OrderAddress;
import com.web.order.models.OrderItem;
import com.web.order.models.OrderProduct;
import com.web.order.repos.OrderItemRepository;
import com.web.order.repos.OrderProductRepository;
import com.web.order.wrapper.CustomerClientWrapper;
import com.web.order.wrapper.PaymentClientWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderProductRepository orderProductRepository;
    private final CustomerClientWrapper customerClientWrapper;
    private final PaymentClientWrapper paymentClientWrapper;
    private final ApplicationEventPublisher eventPublisher;
    private final OrderMapper orderMapper;
    private final ProductEnrichmentService productEnrichmentService;
    private final OrderItemRepository orderItemRepository;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-yyyy")
                    .withZone(ZoneOffset.UTC);

    @Override
    @Transactional
    public OrderResponse createNewOrder(CreateOrderRequest request) {
        log.info("Creating new order for userId={}, itemsCount={}",
                request.customerId(), request.items().size());
        // ✅ 1. Fetch customer
        CustomerOrderResponse customerOrderResponse =
                customerClientWrapper.getCustomerById(request.customerId(),request.addressId());

        // ✅ 2. Validate + prepare batch request
        Set<String> unique = new HashSet<>();
        List<ProductRequestItem> productRequests = new ArrayList<>();

        for (OrderItemRequest item : request.items()) {
            if (item.quantity() <= 0) {
                throw new RuntimeException("Invalid quantity");
            }
            String key = item.productId() + "-" + item.variantId();
            if (!unique.add(key)) {
                throw new RuntimeException("Duplicate product variant");
            }
            productRequests.add(
                    new ProductRequestItem(item.productId(), item.variantId())
            );
        }

        // ✅ 3. Fetch product details (batch)
        List<ProductResponseDTO> response =
                productEnrichmentService.getProducts(productRequests);

        Map<String, ProductResponseDTO> productMap = response.stream()
                .collect(Collectors.toMap(
                        p -> p.productId() + "-" + p.variantId(),
                        Function.identity()
                ));

        // ✅ 4. Create Order FIRST
        OrderItem order = OrderItem.builder()
                .customerId(request.customerId())
                .addressId(customerOrderResponse.addressId())
                .status("CREATED")
                .createdAt(LocalDateTime.now())
                .build();

        // ✅ 5. Create OrderItems
        List<OrderProduct> orderItems = request.items().stream()
                .map(item -> {
                    String key = item.productId() + "-" + item.variantId();
                    ProductResponseDTO product = productMap.get(key);
                    if (product == null) {
                        throw new RuntimeException("Product not found: " + key);
                    }
                    BigDecimal total = product.price().multiply(BigDecimal.valueOf(item.quantity()));
                    return OrderProduct.builder()
                            .productId(product.productId())
                            .variantId(product.variantId())
                            .productName(product.sku())
                            .variantName(product.variantName())
                            .price(product.price())
                            .quantity(item.quantity())
                            .totalPrice(total)
                            .order(order) // 🔗 set relation
                            .build();
                })
                .toList();

        // ✅ 6. Create Address Snapshot
        OrderAddress orderAddress = OrderAddress.builder()
                .addressLine(customerOrderResponse.addressLine1())
                .city(customerOrderResponse.city())
                .state(customerOrderResponse.state())
                .pincode(customerOrderResponse.pincode())
                .country(customerOrderResponse.country())
                .order(order) // 🔗 relation
                .build();

        // ✅ 7. Calculate total
        BigDecimal totalAmount = orderItems.stream()
                .map(OrderProduct::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // ✅ 8. Attach everything to Order
        order.setItems(orderItems);
        order.setOrderAddress(orderAddress);
        order.setTotalAmount(totalAmount);

        // ✅ 9. Save
        OrderItem savedOrder = orderItemRepository.save(order);

        // ✅ 10. Return response
        return mapToResponse(savedOrder);
    }

    private OrderResponse mapToResponse(OrderItem savedOrder) {
        return null;
    }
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

    @Override
    @Transactional(readOnly = true)
    public List<OrderDetailsResponse> getAllOrderDetails(String status) {

        log.info("Fetching orders with status={}", status);

        OrderStatus orderStatus = OrderStatus.valueOf(status.toUpperCase());

        List<OrderProduct> orders =
                orderProductRepository.findByStatusWithItems(orderStatus);

        log.info("Fetched {} orders with status={}", orders.size(), status);

        return buildOrderDetailsResponse(orders);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDetailsResponse> getAllOrdersByUserId(Long userId) {

        log.info("Fetching orders for userId={}", userId);

        List<OrderProduct> orders = orderProductRepository.findByUserId(userId);

        log.info("Found {} orders for userId={}", orders.size(), userId);

        return buildOrderDetailsResponse(orders);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDetailsResponse> getAllOrderDetails() {

        log.info("Fetching all orders");

        List<OrderProduct> orders = orderProductRepository.findAll();

        log.info("Total orders fetched: {}", orders.size());

        return buildOrderDetailsResponse(orders);
    }

    private List<OrderDetailsResponse> buildOrderDetailsResponse(List<OrderProduct> orders) {

        /*if (orders.isEmpty()) {
            log.warn("No orders found for requested query");
            return Collections.emptyList();
        }

        log.debug("Building order details response for {} orders", orders.size());

        // Collect IDs
        List<Long> userIds = orders.stream()
                .map(OrderProduct::getUserId)
                .distinct()
                .toList();

        List<Long> orderIds = orders.stream()
                .map(OrderProduct::getId)
                .toList();

        Set<Long> productIds = orders.stream()
                .flatMap(order -> order.getItems().stream())
                .map(OrderItem::getProductId)
                .collect(Collectors.toSet());

        log.debug("Collected userIds={}, orderIds={}, productIds={}",
                userIds.size(), orderIds.size(), productIds.size());

        // Fetch customers
        log.debug("Calling customer service for {} users", userIds.size());

        List<CustomerResponse> allCustomers =
                customerClientWrapper.getCustomersBulk(userIds);

        Map<Long, CustomerResponse> customerMap = allCustomers.stream()
                .collect(Collectors.toMap(CustomerResponse::userId, p -> p));

        log.debug("Customer service returned {} records", customerMap.size());

        // Fetch payments
        log.debug("Calling payment service for {} orders", orderIds.size());

        List<PaymentResponse> allPayments =
                paymentClientWrapper.getPaymentsBulk(orderIds);

        Map<Long, PaymentResponse> paymentMap = allPayments.stream()
                .collect(Collectors.toMap(PaymentResponse::orderId, p -> p));

        log.debug("Payment service returned {} records", paymentMap.size());

        // Fetch products
        Map<Long, ProductResponse> productMap =
                productEnrichmentService.fetchProductMap(productIds);

        log.debug("Product enrichment returned {} products", productMap.size());

        // Build response
        return orders.stream()
                .map(order -> {

                    CustomerResponse customer = customerMap.get(order.getUserId());

                    PaymentResponse payment = paymentMap.getOrDefault(
                            order.getId(),
                            PaymentResponse.empty(order.getId())
                    );

                    List<OrderDetailItemResponse> itemDetails =
                            mapToDetailItems(order.getItems(), productMap);

                    log.debug("Mapped {} items for orderId={}",
                            itemDetails.size(), order.getId());

                    return orderMapper.getOrderDetailsResponse(
                            order,
                            customer,
                            itemDetails,
                            payment
                    );
                })
                .toList();*/
        return null;
    }

    @Override
    public OrderDetailsResponse getOrderDetails(Long orderId) {

        /*log.info("Fetching order details for orderId={}", orderId);

        OrderProduct orderProduct =
                orderProductRepository.findById(orderId)
                        .orElseThrow(() -> {
                            log.error("Order not found for orderId={}", orderId);
                            return new RuntimeException("Order not found");
                        });

        log.debug("Order entity retrieved for orderId={}", orderId);

        CustomerResponse customer =
                customerClientWrapper.getCustomerById(orderProduct.getUserId());

        log.debug("Customer fetched for userId={}", orderProduct.getUserId());

        PaymentResponse payment =
                paymentClientWrapper.getPaymentByOrderId(orderId);

        log.debug("Payment fetched for orderId={}", orderId);

        Set<Long> productIds =
                productEnrichmentService.getProductIdFromEntity(orderProduct.getItems());

        Map<Long, ProductResponse> productMap =
                productEnrichmentService.fetchProductMap(productIds);

        List<OrderDetailItemResponse> itemDetails =
                mapToDetailItems(orderProduct.getItems(), productMap);

        log.info("Order details successfully built for orderId={}", orderId);

        return orderMapper.getOrderDetailsResponse(orderProduct, customer, itemDetails, payment);*/

        return null;
    }

    private List<OrderDetailItemResponse> mapToDetailItems(
            List<OrderItem> orderItems,
            Map<Long, ProductResponse> productMap) {

        /*log.debug("Mapping {} order items to response", orderItems.size());

        return orderItems.stream()
                .map(item -> {

                    ProductResponse product =
                            productMap.get(item.getProductId());

                    if (product == null) {
                        log.warn("Product details missing for productId={}", item.getProductId());
                    }

                    return new OrderDetailItemResponse(
                            item.getProductId(),
                            product != null ? product.name() : item.getProductName(),
                            item.getPrice(),
                            item.getQuantity()
                    );
                })
                .toList();*/
        return null;
    }
}
