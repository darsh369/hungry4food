package com.sapient.hfforderservice.repo;

import com.sapient.hfforderservice.model.Payment;
import com.sapient.hfforderservice.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    List<Payment> findByOrderIdOrderByCreatedAtAsc(String orderId);

    Optional<Payment> findFirstByOrderIdAndStatus(String orderId, PaymentStatus status);
}
