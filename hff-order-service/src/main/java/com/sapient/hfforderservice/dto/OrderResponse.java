package com.sapient.hfforderservice.dto;

import com.sapient.hfforderservice.model.Order;
import com.sapient.hfforderservice.model.OrderItem;
import com.sapient.hfforderservice.model.OrderStatus;
import com.sapient.hfforderservice.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record OrderResponse(
        String id,
        OrderStatus status,
        String restaurantId,
        String restaurantName,
        String city,
        String customerEmail,
        PaymentMethod paymentMethod,
        boolean paid,
        BigDecimal itemsTotal,
        BigDecimal deliveryFee,
        BigDecimal totalAmount,
        String deliveryAddress,
        List<Item> items,
        /** What the restaurant can move this order to next - drives the merchant UI buttons. */
        Set<OrderStatus> merchantNextStatuses,
        boolean cancellableByCustomer,
        Instant createdAt,
        Instant updatedAt) {

    public record Item(String productId, String name, boolean veg, BigDecimal unitPrice, int quantity,
                       BigDecimal lineTotal) {
        static Item from(OrderItem i) {
            return new Item(i.getProductId(), i.getName(), i.isVeg(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal());
        }
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getStatus(), o.getRestaurantId(), o.getRestaurantName(), o.getCity(),
                o.getCustomerEmail(), o.getPaymentMethod(), o.isPaid(), o.getItemsTotal(), o.getDeliveryFee(),
                o.getTotalAmount(), o.getDeliveryAddress(), o.getItems().stream().map(Item::from).toList(),
                o.getStatus().merchantNext(), o.getStatus().customerCanCancel(), o.getCreatedAt(), o.getUpdatedAt());
    }
}
