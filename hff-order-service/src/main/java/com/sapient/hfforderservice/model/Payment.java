package com.sapient.hfforderservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Every payment attempt is kept (a failed attempt followed by a successful retry is two rows). */
@Entity
@Table(name = "payments", indexes = @Index(name = "idx_payments_order", columnList = "orderId"))
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    private String transactionRef;
    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt;
}
