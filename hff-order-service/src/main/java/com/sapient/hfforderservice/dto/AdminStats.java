package com.sapient.hfforderservice.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminStats(int days, long totalOrders, BigDecimal totalRevenue, BigDecimal averageOrderValue,
                         long customers, List<DailyStat> daily, List<KeyCount> byCity,
                         List<TrendingRestaurant> topRestaurants, List<KeyCount> byStatus) {
}
