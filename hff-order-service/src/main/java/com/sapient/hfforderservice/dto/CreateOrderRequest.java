package com.sapient.hfforderservice.dto;

import com.sapient.hfforderservice.model.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Only ids and quantities. Prices are always looked up on the server. */
public record CreateOrderRequest(
        @NotBlank String restaurantId,
        @NotEmpty @Size(max = 20) List<@Valid Item> items,
        @NotBlank @Size(max = 300) String deliveryAddress,
        @NotNull PaymentMethod paymentMethod) {

    public record Item(@NotBlank String productId, @Min(1) @Max(10) int quantity) {
    }
}
