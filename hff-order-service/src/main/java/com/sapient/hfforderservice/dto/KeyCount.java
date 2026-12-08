package com.sapient.hfforderservice.dto;

import java.math.BigDecimal;

public record KeyCount(String key, Long orders, BigDecimal revenue) {
}
