package com.sapient.hfforderservice.dto;

import com.sapient.hfforderservice.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull OrderStatus status) {
}
