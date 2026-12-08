package com.sapient.hfforderservice.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum OrderStatus {
    PENDING_PAYMENT, PLACED, ACCEPTED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    /** Moves the restaurant is allowed to make. Cancelling from PLACED means "rejected by restaurant". */
    private static final Map<OrderStatus, Set<OrderStatus>> MERCHANT_MOVES = Map.of(
            PLACED, EnumSet.of(ACCEPTED, CANCELLED),
            ACCEPTED, EnumSet.of(PREPARING),
            PREPARING, EnumSet.of(OUT_FOR_DELIVERY),
            OUT_FOR_DELIVERY, EnumSet.of(DELIVERED));

    /** Orders that count as real sales in stats and trending. */
    public static final Set<OrderStatus> CONFIRMED =
            EnumSet.of(PLACED, ACCEPTED, PREPARING, OUT_FOR_DELIVERY, DELIVERED);

    public static final Set<OrderStatus> ACTIVE = EnumSet.of(PLACED, ACCEPTED, PREPARING, OUT_FOR_DELIVERY);

    public Set<OrderStatus> merchantNext() {
        return MERCHANT_MOVES.getOrDefault(this, EnumSet.noneOf(OrderStatus.class));
    }

    public boolean customerCanCancel() {
        return this == PENDING_PAYMENT || this == PLACED;
    }
}
