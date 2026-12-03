
package com.payment.api.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.payment.api.entity.Payment;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);

    Optional<Payment> findByReference(String reference);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    boolean existsByGatewayPaymentId(String gatewayPaymentId);
}
