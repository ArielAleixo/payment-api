
package com.payment.api.service;

import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.payment.api.dto.CreatePaymentRequest;
import com.payment.api.entity.Payment;
import com.payment.api.exception.IdempotencyConflictException;
import com.payment.api.gateway.PaymentGateway;
import com.payment.api.gateway.dto.GatewayPaymentRequest;
import com.payment.api.gateway.dto.GatewayPaymentResponse;
import com.payment.api.repository.PaymentRepository;
import java.util.UUID;
import com.payment.api.exception.PaymentNotFoundException;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final IdempotencyKeyValidator idempotencyKeyValidator;
    private final PaymentReservationService paymentReservationService;
    private final PaymentUpdateService paymentUpdateService;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentGateway paymentGateway,
            IdempotencyKeyValidator idempotencyKeyValidator,
            PaymentReservationService paymentReservationService,
            PaymentUpdateService paymentUpdateService) {

        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.idempotencyKeyValidator = idempotencyKeyValidator;
        this.paymentReservationService = paymentReservationService;
        this.paymentUpdateService = paymentUpdateService;
    }

    public Payment checkIdempotency(
            String idempotencyKey,
            CreatePaymentRequest request) {

        idempotencyKeyValidator.validate(idempotencyKey);

        Optional<Payment> existingPayment =
                paymentRepository.findByIdempotencyKey(idempotencyKey);

        if (existingPayment.isEmpty()) {
            return null;
        }

        Payment payment = existingPayment.get();

        /* A reused key must represent exactly the same payment request.
        compareTo() compares monetary values regardless of BigDecimal scale.*/
        
        boolean sameRequest =
                payment.getAmount().compareTo(request.amount()) == 0
                && Objects.equals(payment.getCurrency(), request.currency())
                && Objects.equals(payment.getReference(), request.reference())
                && Objects.equals(payment.getMethod(), request.method());

        if (!sameRequest) {
            throw new IdempotencyConflictException(
                    "Idempotency-Key was already used with a different request"
            );
        }

        return payment;
    }

    public Payment createPayment(
            String idempotencyKey,
            CreatePaymentRequest request) {

    	/*Reserve the payment before contacting the external gateway.
        This ensures the idempotency key is persisted before processing starts.*/
    	
        ReservationResult reservation =
                reserveOrGetPayment(idempotencyKey, request);

        // Existing payment: do not call the gateway again.
        if (!reservation.created()) {
            return reservation.payment();
        }

        Payment payment = reservation.payment();

        GatewayPaymentRequest gatewayRequest =
                new GatewayPaymentRequest(
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getReference(),
                        payment.getMethod()
                );

        // Only newly reserved payments are submitted to the gateway.
        GatewayPaymentResponse gatewayResponse =
                paymentGateway.createPayment(gatewayRequest);

        if (gatewayResponse == null) {
            throw new IllegalStateException(
                    "Gateway returned an empty response"
            );
        }

        // Synchronize the local payment with the gateway response.
        return paymentUpdateService.updateFromGateway(
                payment.getId(),
                gatewayResponse
        );
    }

    public Payment getPaymentById(UUID id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Payment not found: " + id
                ));
    }

    private ReservationResult reserveOrGetPayment(
            String idempotencyKey,
            CreatePaymentRequest request) {

        idempotencyKeyValidator.validate(idempotencyKey);

        // Fast path: reuse an existing payment when the request is identical.
        Payment existingPayment =
                checkIdempotency(idempotencyKey, request);

        if (existingPayment != null) {
            return new ReservationResult(existingPayment, false);
        }

        try {
            Payment newPayment =
                    paymentReservationService.reserve(
                            idempotencyKey,
                            request
                    );

            return new ReservationResult(newPayment, true);

        } catch (DataIntegrityViolationException exception) {

        	/* Another concurrent request may have reserved the same key.
            Recheck the database instead of attempting another gateway call.*/
            Payment paymentCreatedByAnotherRequest =
                    checkIdempotency(idempotencyKey, request);

            if (paymentCreatedByAnotherRequest != null) {
                return new ReservationResult(
                        paymentCreatedByAnotherRequest,
                        false
                );
            }

            /* Preserve the original database error if it was not an
            idempotency race that could be resolved by finding the payment.*/
            throw exception;
        }
    }

    /* Indicates whether this request created the reservation or reused
    a payment previously created by another request.*/
    private record ReservationResult(
            Payment payment,
            boolean created) {
    }
}
