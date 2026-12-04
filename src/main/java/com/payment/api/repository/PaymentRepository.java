
package com.payment.api.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.payment.api.entity.Payment;

 /* Repository responsible for payment persistence and database queries.
 
 Extends JpaRepository to inherit standard CRUD operations
 without requiring manual SQL implementations.*/
@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

     /* Finds a payment using the identifier assigned by the gateway.
     Optional indicates that the payment may not exist.*/
    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);

     // Finds a payment using its business reference.
    Optional<Payment> findByReference(String reference);

     /* Finds a payment using the idempotency key provided by the client.     
     Used to detect repeated requests and prevent duplicate processing.*/
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

     /* Checks whether a payment with the specified gateway identifier exists.
     Returns a boolean instead of loading the entire entity.*/
    boolean existsByGatewayPaymentId(String gatewayPaymentId);
}
