package com.sapient.hfforderservice.web;

import com.sapient.hfforderservice.dto.AdminStats;
import com.sapient.hfforderservice.dto.CreateOrderRequest;
import com.sapient.hfforderservice.dto.OrderResponse;
import com.sapient.hfforderservice.dto.PageResponse;
import com.sapient.hfforderservice.dto.PayRequest;
import com.sapient.hfforderservice.dto.StatusUpdateRequest;
import com.sapient.hfforderservice.dto.TrendingRestaurant;
import com.sapient.hfforderservice.service.AdminStatsService;
import com.sapient.hfforderservice.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@Validated
public class OrderController {

    private static final String ID = "X-User-Id";
    private static final String EMAIL = "X-User-Email";
    private static final String ROLE = "X-User-Role";

    private final OrderService orders;
    private final AdminStatsService adminStats;

    public OrderController(OrderService orders, AdminStatsService adminStats) {
        this.orders = orders;
        this.adminStats = adminStats;
    }

    // ---------- customer ----------

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@RequestHeader(value = ID, required = false) String userId,
                                @RequestHeader(value = EMAIL, required = false) String email,
                                @RequestHeader(value = ROLE, required = false) String role,
                                @Valid @RequestBody CreateOrderRequest req) {
        return orders.create(Caller.require(userId, email, role, "CUSTOMER"), req);
    }

    @PostMapping("/{id}/pay")
    public OrderResponse pay(@RequestHeader(value = ID, required = false) String userId,
                             @RequestHeader(value = EMAIL, required = false) String email,
                             @RequestHeader(value = ROLE, required = false) String role,
                             @PathVariable String id,
                             @RequestBody(required = false) PayRequest req) {
        boolean fail = req != null && req.simulateFailure();
        return orders.pay(Caller.require(userId, email, role, "CUSTOMER"), id, fail);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@RequestHeader(value = ID, required = false) String userId,
                                @RequestHeader(value = EMAIL, required = false) String email,
                                @RequestHeader(value = ROLE, required = false) String role,
                                @PathVariable String id) {
        return orders.cancelByCustomer(Caller.require(userId, email, role, "CUSTOMER"), id);
    }

    @GetMapping("/me")
    public PageResponse<OrderResponse> myOrders(@RequestHeader(value = ID, required = false) String userId,
                                                @RequestHeader(value = EMAIL, required = false) String email,
                                                @RequestHeader(value = ROLE, required = false) String role,
                                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                                @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return orders.customerOrders(Caller.require(userId, email, role, "CUSTOMER"), page, size);
    }

    // ---------- restaurant ----------

    @GetMapping("/restaurant")
    public PageResponse<OrderResponse> restaurantOrders(@RequestHeader(value = ID, required = false) String userId,
                                                        @RequestHeader(value = EMAIL, required = false) String email,
                                                        @RequestHeader(value = ROLE, required = false) String role,
                                                        @RequestParam(defaultValue = "active") String scope,
                                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                                        @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return orders.restaurantOrders(Caller.require(userId, email, role, "MERCHANT"), scope, page, size);
    }

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@RequestHeader(value = ID, required = false) String userId,
                                      @RequestHeader(value = EMAIL, required = false) String email,
                                      @RequestHeader(value = ROLE, required = false) String role,
                                      @PathVariable String id,
                                      @Valid @RequestBody StatusUpdateRequest req) {
        return orders.updateStatusByMerchant(Caller.require(userId, email, role, "MERCHANT"), id, req.status());
    }

    // ---------- admin ----------

    @GetMapping("/admin/stats")
    public AdminStats stats(@RequestHeader(value = ID, required = false) String userId,
                            @RequestHeader(value = EMAIL, required = false) String email,
                            @RequestHeader(value = ROLE, required = false) String role,
                            @RequestParam(defaultValue = "14") @Min(1) @Max(90) int days) {
        Caller.require(userId, email, role, "ADMIN");
        return adminStats.stats(days);
    }

    // ---------- shared / public ----------

    /** Public: most-ordered restaurants in a city over the last N days. */
    @GetMapping("/trending")
    public List<TrendingRestaurant> trending(@RequestParam String city,
                                             @RequestParam(defaultValue = "7") @Min(1) @Max(30) int days,
                                             @RequestParam(defaultValue = "6") @Min(1) @Max(20) int limit) {
        return orders.trending(city, days, limit);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@RequestHeader(value = ID, required = false) String userId,
                             @RequestHeader(value = EMAIL, required = false) String email,
                             @RequestHeader(value = ROLE, required = false) String role,
                             @PathVariable String id) {
        return orders.get(Caller.require(userId, email, role), id);
    }
}
