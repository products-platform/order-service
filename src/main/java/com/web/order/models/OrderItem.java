package com.web.order.models;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "orders")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderId;

    @Column(nullable = false)
    private Long customerId;

    // reference to customer address
    private Long addressId;

    private BigDecimal totalAmount;

    private String status;

    private LocalDateTime createdAt = LocalDateTime.now();

    // ✅ One order → many items
    @OneToMany(mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    private List<OrderProduct> items = new ArrayList<>();

    // ✅ One order → one address snapshot
    @OneToOne(mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    private OrderAddress orderAddress;

    // getters & setters
}
