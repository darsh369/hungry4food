package com.sapient.hfforderservice.service;

import com.sapient.hfforderservice.model.PaymentMethod;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Stand-in for a real gateway (Razorpay / Stripe test mode would plug in here).
 * The important part is that the amount and the result are decided on the server, never by the client.
 */
@Component
public class MockPaymentGateway {

    public record Result(boolean success, String transactionRef, String failureReason) {
    }

    public Result charge(String orderId, BigDecimal amount, PaymentMethod method, boolean simulateFailure) {
        if (simulateFailure) {
            return new Result(false, null, "Payment declined by bank (simulated)");
        }
        return new Result(true, "MOCK-" + method.name() + "-" + UUID.randomUUID(), null);
    }
}
