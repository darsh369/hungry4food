package com.sapient.hfforderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class UnpaidOrderCleanup {

    private static final Logger log = LoggerFactory.getLogger(UnpaidOrderCleanup.class);

    private final OrderService orders;
    private final Duration timeout;

    public UnpaidOrderCleanup(OrderService orders, @Value("${app.unpaid-order-timeout-minutes}") long minutes) {
        this.orders = orders;
        this.timeout = Duration.ofMinutes(minutes);
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void run() {
        int cancelled = orders.cancelStaleUnpaidOrders(timeout);
        if (cancelled > 0) {
            log.info("Cancelled {} unpaid orders older than {}", cancelled, timeout);
        }
    }
}
