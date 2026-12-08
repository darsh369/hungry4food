package com.sapient.hfforderservice.service;

import com.sapient.hfforderservice.client.MerchantClient;
import com.sapient.hfforderservice.client.MerchantMenu;
import com.sapient.hfforderservice.dto.CreateOrderRequest;
import com.sapient.hfforderservice.dto.OrderResponse;
import com.sapient.hfforderservice.dto.PageResponse;
import com.sapient.hfforderservice.dto.TrendingRestaurant;
import com.sapient.hfforderservice.model.Order;
import com.sapient.hfforderservice.model.OrderItem;
import com.sapient.hfforderservice.model.OrderStatus;
import com.sapient.hfforderservice.model.Payment;
import com.sapient.hfforderservice.model.PaymentMethod;
import com.sapient.hfforderservice.model.PaymentStatus;
import com.sapient.hfforderservice.repo.OrderRepository;
import com.sapient.hfforderservice.repo.PaymentRepository;
import com.sapient.hfforderservice.web.ApiException;
import com.sapient.hfforderservice.web.Caller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final MerchantClient merchant;
    private final MockPaymentGateway gateway;
    private final Clock clock;
    private final BigDecimal deliveryFee;
    private final BigDecimal freeDeliveryAbove;

    public OrderService(OrderRepository orders, PaymentRepository payments, MerchantClient merchant,
                        MockPaymentGateway gateway, Clock clock,
                        @Value("${app.delivery.fee}") BigDecimal deliveryFee,
                        @Value("${app.delivery.free-above}") BigDecimal freeDeliveryAbove) {
        this.orders = orders;
        this.payments = payments;
        this.merchant = merchant;
        this.gateway = gateway;
        this.clock = clock;
        this.deliveryFee = deliveryFee;
        this.freeDeliveryAbove = freeDeliveryAbove;
    }

    /**
     * Prices, availability and opening hours are all checked against the merchant service here,
     * so a client cannot change what it pays.
     */
    @Transactional
    public OrderResponse create(Caller customer, CreateOrderRequest req) {
        MerchantMenu menu = merchant.menu(req.restaurantId());
        MerchantMenu.Restaurant restaurant = menu.restaurant();
        if (!restaurant.open()) {
            throw new ApiException(HttpStatus.CONFLICT, "RESTAURANT_CLOSED", restaurant.name() + " is closed right now");
        }
        Map<String, MerchantMenu.Product> available = menu.products().stream()
                .filter(MerchantMenu.Product::available)
                .collect(Collectors.toMap(MerchantMenu.Product::id, Function.identity()));

        // Merge duplicate lines for the same product.
        Map<String, Integer> quantities = new LinkedHashMap<>();
        req.items().forEach(i -> quantities.merge(i.productId(), i.quantity(), Integer::sum));

        Order order = new Order();
        order.setId(UUID.randomUUID().toString());
        order.setUserId(customer.userId());
        order.setCustomerEmail(customer.email());
        order.setRestaurantId(restaurant.id());
        order.setRestaurantName(restaurant.name());
        order.setRestaurantOwnerId(restaurant.ownerId());
        String city = restaurant.address() == null ? "" : restaurant.address().city();
        order.setCity(city);
        order.setCityKey(city == null ? "" : city.trim().toLowerCase(Locale.ROOT));
        order.setDeliveryAddress(req.deliveryAddress().trim());
        order.setPaymentMethod(req.paymentMethod());

        BigDecimal itemsTotal = BigDecimal.ZERO;
        for (Map.Entry<String, Integer> line : quantities.entrySet()) {
            MerchantMenu.Product product = available.get(line.getKey());
            if (product == null) {
                throw new ApiException(HttpStatus.CONFLICT, "ITEM_UNAVAILABLE",
                        "One of the items in your cart is no longer available. Please refresh the menu.");
            }
            if (line.getValue() > 10) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "TOO_MANY", "At most 10 of each item per order");
            }
            OrderItem item = new OrderItem();
            item.setProductId(product.id());
            item.setName(product.name());
            item.setVeg(product.veg());
            item.setUnitPrice(product.price());
            item.setQuantity(line.getValue());
            item.setLineTotal(product.price().multiply(BigDecimal.valueOf(line.getValue())));
            order.addItem(item);
            itemsTotal = itemsTotal.add(item.getLineTotal());
        }
        BigDecimal fee = itemsTotal.compareTo(freeDeliveryAbove) >= 0 ? BigDecimal.ZERO : deliveryFee;
        order.setItemsTotal(scale(itemsTotal));
        order.setDeliveryFee(scale(fee));
        order.setTotalAmount(scale(itemsTotal.add(fee)));

        // Cash orders go straight to the restaurant; online ones wait for payment.
        order.setStatus(req.paymentMethod() == PaymentMethod.CASH_ON_DELIVERY
                ? OrderStatus.PLACED : OrderStatus.PENDING_PAYMENT);
        Instant now = Instant.now(clock);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        return OrderResponse.from(orders.save(order));
    }

    /** A failed attempt is still saved (noRollbackFor), so the payment history shows it. */
    @Transactional(noRollbackFor = ApiException.class)
    public OrderResponse pay(Caller customer, String orderId, boolean simulateFailure) {
        Order order = load(orderId);
        requireOwner(customer, order);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT, "NOT_PAYABLE", "This order is not waiting for payment");
        }
        MockPaymentGateway.Result result = gateway.charge(order.getId(), order.getTotalAmount(),
                order.getPaymentMethod(), simulateFailure);
        recordPayment(order, result.success() ? PaymentStatus.SUCCESS : PaymentStatus.FAILED,
                result.transactionRef(), result.failureReason());
        if (!result.success()) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "PAYMENT_FAILED",
                    result.failureReason() + ". You can try again.");
        }
        order.setPaid(true);
        order.setStatus(OrderStatus.PLACED);
        order.setUpdatedAt(Instant.now(clock));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelByCustomer(Caller customer, String orderId) {
        Order order = load(orderId);
        requireOwner(customer, order);
        if (!order.getStatus().customerCanCancel()) {
            throw new ApiException(HttpStatus.CONFLICT, "CANNOT_CANCEL",
                    "The restaurant has already accepted this order, so it can no longer be cancelled");
        }
        cancel(order);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateStatusByMerchant(Caller merchantUser, String orderId, OrderStatus next) {
        Order order = load(orderId);
        if (!order.getRestaurantOwnerId().equals(merchantUser.userId())) {
            throw notFound();
        }
        if (!order.getStatus().merchantNext().contains(next)) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_TRANSITION",
                    "Cannot move an order from " + order.getStatus() + " to " + next);
        }
        if (next == OrderStatus.CANCELLED) {
            cancel(order);
        } else {
            order.setStatus(next);
            if (next == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.CASH_ON_DELIVERY) {
                recordPayment(order, PaymentStatus.SUCCESS, "COD-" + order.getId(), null);
                order.setPaid(true);
            }
            order.setUpdatedAt(Instant.now(clock));
        }
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Caller caller, String orderId) {
        Order order = load(orderId);
        boolean allowed = caller.is("ADMIN")
                || (caller.is("CUSTOMER") && order.getUserId().equals(caller.userId()))
                || (caller.is("MERCHANT") && order.getRestaurantOwnerId().equals(caller.userId()));
        if (!allowed) {
            throw notFound();
        }
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> customerOrders(Caller customer, int page, int size) {
        return PageResponse.of(orders.findByUserIdOrderByCreatedAtDesc(customer.userId(), PageRequest.of(page, size)),
                OrderResponse::from);
    }

    /** scope = "active" (default) for the kitchen view, or "all" for history. */
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> restaurantOrders(Caller merchantUser, String scope, int page, int size) {
        Set<OrderStatus> statuses = "all".equalsIgnoreCase(scope)
                ? EnumSet.complementOf(EnumSet.of(OrderStatus.PENDING_PAYMENT))
                : OrderStatus.ACTIVE;
        return PageResponse.of(orders.findByRestaurantOwnerIdAndStatusInOrderByCreatedAtDesc(
                merchantUser.userId(), statuses, PageRequest.of(page, size)), OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public List<TrendingRestaurant> trending(String city, int days, int limit) {
        Instant since = Instant.now(clock).minus(Duration.ofDays(days));
        return orders.trending(city.trim().toLowerCase(Locale.ROOT), since, OrderStatus.CONFIRMED,
                PageRequest.of(0, limit));
    }

    /** Online orders that were never paid are cancelled automatically so they don't clutter history. */
    @Transactional
    public int cancelStaleUnpaidOrders(Duration olderThan) {
        List<Order> stale = orders.findByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT,
                Instant.now(clock).minus(olderThan));
        stale.forEach(this::cancel);
        return stale.size();
    }

    private void cancel(Order order) {
        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(Instant.now(clock));
        if (order.isPaid()) {
            // Simulated refund of the successful online payment.
            payments.findFirstByOrderIdAndStatus(order.getId(), PaymentStatus.SUCCESS).ifPresent(p -> {
                p.setStatus(PaymentStatus.REFUNDED);
                payments.save(p);
            });
            order.setPaid(false);
        }
    }

    private void recordPayment(Order order, PaymentStatus status, String ref, String reason) {
        Payment p = new Payment();
        p.setId(UUID.randomUUID().toString());
        p.setOrderId(order.getId());
        p.setMethod(order.getPaymentMethod());
        p.setStatus(status);
        p.setAmount(order.getTotalAmount());
        p.setTransactionRef(ref);
        p.setFailureReason(reason);
        p.setCreatedAt(Instant.now(clock));
        payments.save(p);
    }

    private Order load(String id) {
        return orders.findWithItemsById(id).orElseThrow(this::notFound);
    }

    private void requireOwner(Caller customer, Order order) {
        if (!order.getUserId().equals(customer.userId())) {
            throw notFound();
        }
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Order not found");
    }

    private static BigDecimal scale(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
