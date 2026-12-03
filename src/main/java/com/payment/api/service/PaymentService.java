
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

        GatewayPaymentResponse gatewayResponse =
                paymentGateway.createPayment(gatewayRequest);

        if (gatewayResponse == null) {
            throw new IllegalStateException(
                    "Gateway returned an empty response"
            );
        }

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

            Payment paymentCreatedByAnotherRequest =
                    checkIdempotency(idempotencyKey, request);

            if (paymentCreatedByAnotherRequest != null) {
                return new ReservationResult(
                        paymentCreatedByAnotherRequest,
                        false
                );
            }

            throw exception;
        }
    }

    private record ReservationResult(
            Payment payment,
            boolean created) {
    }
}
