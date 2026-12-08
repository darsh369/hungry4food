package com.sapient.hfforderservice.dto;

import com.sapient.hfforderservice.model.OrderStatus;

import java.math.BigDecimal;

public record StatusCount(OrderStatus status, Long orders, BigDecimal revenue) {
}
