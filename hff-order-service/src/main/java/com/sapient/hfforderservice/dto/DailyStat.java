package com.sapient.hfforderservice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyStat(LocalDate day, long orders, BigDecimal revenue) {
}
