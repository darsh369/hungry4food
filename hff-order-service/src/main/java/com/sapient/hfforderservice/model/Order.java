package com.sapient.hfforderservice.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Entity name avoids the JPQL keyword ORDER; the table is "orders". */
@Entity(name = "CustomerOrder")
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_user", columnList = "userId, createdAt"),
        @Index(name = "idx_orders_owner", columnList = "restaurantOwnerId, createdAt"),
        @Index(name = "idx_orders_city", columnList = "cityKey, createdAt"),
        @Index(name = "idx_orders_status", columnList = "status, createdAt")})
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @Column(length = 36)
    private String id;

    /** Optimistic locking: two status updates at the same moment cannot overwrite each other. */
    @Version
    private Long version;

    @Column(nullable = false, length = 64)
    private String userId;
    private String customerEmail;

    @Column(nullable = false, length = 64)
    private String restaurantId;
    private String restaurantName;
    @Column(nullable = false, length = 64)
    private String restaurantOwnerId;

    private String city;
    @Column(length = 64)
    private String cityKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PaymentMethod paymentMethod;

    private boolean paid;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal itemsTotal;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryFee;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(length = 300)
    private String deliveryAddress;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false)
    private Instant createdAt;
    private Instant updatedAt;

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
    }
}
