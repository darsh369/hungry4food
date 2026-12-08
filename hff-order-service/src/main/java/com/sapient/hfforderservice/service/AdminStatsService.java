package com.sapient.hfforderservice.service;

import com.sapient.hfforderservice.dto.AdminStats;
import com.sapient.hfforderservice.dto.DailyStat;
import com.sapient.hfforderservice.dto.KeyCount;
import com.sapient.hfforderservice.model.OrderStatus;
import com.sapient.hfforderservice.repo.OrderRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class AdminStatsService {

    private final OrderRepository orders;
    private final Clock clock;

    public AdminStatsService(OrderRepository orders, Clock clock) {
        this.orders = orders;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AdminStats stats(int days) {
        LocalDate today = LocalDate.now(clock);
        LocalDate firstDay = today.minusDays(days - 1L);
        Instant since = firstDay.atStartOfDay(clock.getZone()).toInstant();

        // Pre-fill every day so the chart has no gaps.
        Map<LocalDate, long[]> counts = new TreeMap<>();
        Map<LocalDate, BigDecimal> revenue = new TreeMap<>();
        for (LocalDate d = firstDay; !d.isAfter(today); d = d.plusDays(1)) {
            counts.put(d, new long[]{0});
            revenue.put(d, BigDecimal.ZERO);
        }
        long totalOrders = 0;
        BigDecimal totalRevenue = BigDecimal.ZERO;
        for (Object[] row : orders.createdAndTotalSince(since, OrderStatus.CONFIRMED)) {
            LocalDate day = ((Instant) row[0]).atZone(clock.getZone()).toLocalDate();
            BigDecimal amount = (BigDecimal) row[1];
            if (counts.containsKey(day)) {
                counts.get(day)[0]++;
                revenue.merge(day, amount, BigDecimal::add);
            }
            totalOrders++;
            totalRevenue = totalRevenue.add(amount);
        }
        List<DailyStat> daily = new ArrayList<>();
        counts.forEach((day, c) -> daily.add(new DailyStat(day, c[0], revenue.get(day))));

        BigDecimal average = totalOrders == 0 ? BigDecimal.ZERO
                : totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);

        List<KeyCount> byStatus = orders.byStatus(since).stream()
                .map(s -> new KeyCount(s.status().name(), s.orders(), s.revenue()))
                .toList();

        return new AdminStats(days, totalOrders, totalRevenue, average,
                orders.distinctCustomers(since, OrderStatus.CONFIRMED),
                daily,
                orders.revenueByCity(since, OrderStatus.CONFIRMED),
                orders.topRestaurants(since, OrderStatus.CONFIRMED, PageRequest.of(0, 5)),
                byStatus);
    }
}
