package com.sapient.hfforderservice.service;

import com.sapient.hfforderservice.client.MerchantClient;
import com.sapient.hfforderservice.client.MerchantMenu;
import com.sapient.hfforderservice.dto.CreateOrderRequest;
import com.sapient.hfforderservice.dto.OrderResponse;
import com.sapient.hfforderservice.model.Order;
import com.sapient.hfforderservice.model.OrderStatus;
import com.sapient.hfforderservice.model.Payment;
import com.sapient.hfforderservice.model.PaymentMethod;
import com.sapient.hfforderservice.model.PaymentStatus;
import com.sapient.hfforderservice.repo.OrderRepository;
import com.sapient.hfforderservice.repo.PaymentRepository;
import com.sapient.hfforderservice.web.ApiException;
import com.sapient.hfforderservice.web.Caller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private final Caller customer = new Caller("cust-1", "c@x.com", "CUSTOMER");
    private final Caller owner = new Caller("owner-1", "m@x.com", "MERCHANT");
    private final Map<String, Order> db = new HashMap<>();

    private OrderRepository orders;
    private PaymentRepository payments;
    private MerchantClient merchant;
    private OrderService service;

    @BeforeEach
    void setUp() {
        orders = mock(OrderRepository.class);
        payments = mock(PaymentRepository.class);
        merchant = mock(MerchantClient.class);
        when(orders.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            db.put(o.getId(), o);
            return o;
        });
        when(orders.findWithItemsById(anyString())).thenAnswer(inv -> Optional.ofNullable(db.get(inv.getArgument(0))));
        service = new OrderService(orders, payments, merchant, new MockPaymentGateway(), Clock.systemUTC(),
                new BigDecimal("40"), new BigDecimal("499"));
    }

    private void menu(boolean open) {
        when(merchant.menu("r1")).thenReturn(new MerchantMenu(
                new MerchantMenu.Restaurant("r1", "owner-1", "Biryani Bliss", open, new MerchantMenu.Address("Bengaluru")),
                List.of(new MerchantMenu.Product("p1", "Chicken Biryani", new BigDecimal("289"), false, true),
                        new MerchantMenu.Product("p2", "Raita", new BigDecimal("40"), true, true),
                        new MerchantMenu.Product("p3", "Sold out", new BigDecimal("10"), true, false))));
    }

    private CreateOrderRequest request(PaymentMethod method, CreateOrderRequest.Item... items) {
        return new CreateOrderRequest("r1", List.of(items), "12 MG Road", method);
    }

    @Test
    void pricesComeFromTheMenuAndDeliveryFeeApplies() {
        menu(true);
        OrderResponse o = service.create(customer, request(PaymentMethod.UPI,
                new CreateOrderRequest.Item("p1", 1), new CreateOrderRequest.Item("p2", 2)));

        assertThat(o.itemsTotal()).isEqualByComparingTo("369");
        assertThat(o.deliveryFee()).isEqualByComparingTo("40");
        assertThat(o.totalAmount()).isEqualByComparingTo("409");
        assertThat(o.status()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(o.city()).isEqualTo("Bengaluru");
    }

    @Test
    void freeDeliveryAboveThresholdAndDuplicateLinesMerge() {
        menu(true);
        OrderResponse o = service.create(customer, request(PaymentMethod.CASH_ON_DELIVERY,
                new CreateOrderRequest.Item("p1", 1), new CreateOrderRequest.Item("p1", 1)));

        assertThat(o.items()).hasSize(1);
        assertThat(o.items().get(0).quantity()).isEqualTo(2);
        assertThat(o.deliveryFee()).isEqualByComparingTo("0");
        assertThat(o.status()).isEqualTo(OrderStatus.PLACED);
    }

    @Test
    void closedRestaurantOrUnavailableItemIsRejected() {
        menu(false);
        assertThatThrownBy(() -> service.create(customer, request(PaymentMethod.UPI, new CreateOrderRequest.Item("p1", 1))))
                .isInstanceOf(ApiException.class).hasMessageContaining("closed");

        menu(true);
        assertThatThrownBy(() -> service.create(customer, request(PaymentMethod.UPI, new CreateOrderRequest.Item("p3", 1))))
                .isInstanceOf(ApiException.class).hasMessageContaining("no longer available");
    }

    @Test
    void failedPaymentKeepsOrderPendingAndRecordsAttempt() {
        menu(true);
        String id = service.create(customer, request(PaymentMethod.CARD, new CreateOrderRequest.Item("p1", 1))).id();

        assertThatThrownBy(() -> service.pay(customer, id, true))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        assertThat(db.get(id).getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);

        OrderResponse paid = service.pay(customer, id, false);
        assertThat(paid.status()).isEqualTo(OrderStatus.PLACED);
        assertThat(paid.paid()).isTrue();

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(payments, atLeastOnce()).save(saved.capture());
        assertThat(saved.getAllValues()).extracting(Payment::getStatus)
                .containsExactly(PaymentStatus.FAILED, PaymentStatus.SUCCESS);
    }

    @Test
    void anotherCustomerCannotSeeOrPayTheOrder() {
        menu(true);
        String id = service.create(customer, request(PaymentMethod.UPI, new CreateOrderRequest.Item("p1", 1))).id();
        Caller stranger = new Caller("cust-2", "s@x.com", "CUSTOMER");

        assertThatThrownBy(() -> service.pay(stranger, id, false))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThatThrownBy(() -> service.get(stranger, id)).isInstanceOf(ApiException.class);
    }

    @Test
    void merchantFollowsTheStatusFlowForTheirOwnOrdersOnly() {
        menu(true);
        String id = service.create(customer, request(PaymentMethod.CASH_ON_DELIVERY, new CreateOrderRequest.Item("p1", 1))).id();

        assertThatThrownBy(() -> service.updateStatusByMerchant(new Caller("owner-2", "", "MERCHANT"), id, OrderStatus.ACCEPTED))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.updateStatusByMerchant(owner, id, OrderStatus.DELIVERED))
                .isInstanceOf(ApiException.class).hasMessageContaining("Cannot move");

        service.updateStatusByMerchant(owner, id, OrderStatus.ACCEPTED);
        service.updateStatusByMerchant(owner, id, OrderStatus.PREPARING);
        service.updateStatusByMerchant(owner, id, OrderStatus.OUT_FOR_DELIVERY);
        OrderResponse done = service.updateStatusByMerchant(owner, id, OrderStatus.DELIVERED);

        assertThat(done.status()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(done.paid()).isTrue(); // cash collected on delivery
    }

    @Test
    void customerCannotCancelOnceAccepted() {
        menu(true);
        String id = service.create(customer, request(PaymentMethod.CASH_ON_DELIVERY, new CreateOrderRequest.Item("p1", 1))).id();
        service.updateStatusByMerchant(owner, id, OrderStatus.ACCEPTED);

        assertThatThrownBy(() -> service.cancelByCustomer(customer, id)).isInstanceOf(ApiException.class);
    }
}
