
package com.payment.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.payment.api.dto.CreatePaymentRequest;
import com.payment.api.entity.Payment;
import com.payment.api.enums.PaymentStatus;
import com.payment.api.exception.IdempotencyConflictException;
import com.payment.api.gateway.PaymentGateway;
import com.payment.api.gateway.dto.GatewayPaymentResponse;
import com.payment.api.repository.PaymentRepository;

import java.util.UUID;

import com.payment.api.exception.PaymentNotFoundException;

class PaymentServiceTest {

    private PaymentRepository paymentRepository;
    private PaymentGateway paymentGateway;
    private PaymentReservationService paymentReservationService;
    private PaymentUpdateService paymentUpdateService;
    private PaymentService paymentService;

    private CreatePaymentRequest request;

    @BeforeEach
    void setUp() {
        paymentRepository = mock(PaymentRepository.class);
        paymentGateway = mock(PaymentGateway.class);
        paymentReservationService = mock(PaymentReservationService.class);
        paymentUpdateService = mock(PaymentUpdateService.class);

        paymentService = new PaymentService(
                paymentRepository,
                paymentGateway,
                new IdempotencyKeyValidator(),
                paymentReservationService,
                paymentUpdateService
        );

        request = new CreatePaymentRequest(
                new BigDecimal("42.75"),
                "BRL",
                "PAYMENT-TEST-001",
                "PIX"
        );
    }

    @Test
    void shouldReturnExistingPaymentWithoutCallingGateway() {
        Payment existingPayment = Payment.create(
                "test-key",
                request.amount(),
                request.currency(),
                request.reference(),
                request.method()
        );

        when(paymentRepository.findByIdempotencyKey("test-key"))
                .thenReturn(Optional.of(existingPayment));

        Payment result = paymentService.createPayment(
                "test-key",
                request
        );

        assertSame(existingPayment, result);

        verify(paymentGateway, never())
                .createPayment(any());

        verify(paymentReservationService, never())
                .reserve(anyString(), any());
    }

    @Test
    void shouldRejectIdempotencyKeyWithDifferentRequest() {
        Payment existingPayment = Payment.create(
                "test-key",
                new BigDecimal("42.75"),
                "BRL",
                "PAYMENT-TEST-001",
                "PIX"
        );

        CreatePaymentRequest differentRequest =
                new CreatePaymentRequest(
                        new BigDecimal("100.00"),
                        "BRL",
                        "PAYMENT-TEST-001",
                        "PIX"
                );

        when(paymentRepository.findByIdempotencyKey("test-key"))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(
                IdempotencyConflictException.class,
                () -> paymentService.createPayment(
                        "test-key",
                        differentRequest
                )
        );

        verify(paymentGateway, never())
                .createPayment(any());
    }

    @Test
    void shouldCreatePaymentAndCallGatewayOnce() {
        Payment reservedPayment = Payment.create(
                "test-key",
                request.amount(),
                request.currency(),
                request.reference(),
                request.method()
        );

        GatewayPaymentResponse gatewayResponse =
                new GatewayPaymentResponse(
                        request.amount(),
                        request.currency(),
                        request.reference(),
                        request.method(),
                        "gateway-test-123",
                        "pix",
                        "pending",
                        "staging",
                        true,
                        OffsetDateTime.now(),
                        "SIMULATED_PIX_CODE"
                );

        when(paymentRepository.findByIdempotencyKey("test-key"))
                .thenReturn(Optional.empty());

        when(paymentReservationService.reserve("test-key", request))
                .thenReturn(reservedPayment);

        when(paymentGateway.createPayment(any()))
                .thenReturn(gatewayResponse);

        when(paymentUpdateService.updateFromGateway(
                nullable(java.util.UUID.class),
                any(GatewayPaymentResponse.class)
        )).thenReturn(reservedPayment);

        Payment result = paymentService.createPayment(
                "test-key",
                request
        );

        assertSame(reservedPayment, result);

        verify(paymentReservationService)
                .reserve("test-key", request);

        verify(paymentGateway)
                .createPayment(any());

        verify(paymentUpdateService)
                .updateFromGateway(
                        nullable(java.util.UUID.class),
                        any(GatewayPaymentResponse.class)
                );
    }

    @Test
    void shouldHandleConcurrentReservationWithoutCallingGatewayAgain() {
        Payment paymentCreatedByAnotherRequest = Payment.create(
                "test-key",
                request.amount(),
                request.currency(),
                request.reference(),
                request.method()
        );

        when(paymentRepository.findByIdempotencyKey("test-key"))
                .thenReturn(
                        Optional.empty(),
                        Optional.of(paymentCreatedByAnotherRequest)
                );

        when(paymentReservationService.reserve("test-key", request))
                .thenThrow(new DataIntegrityViolationException(
                        "Unique constraint violation"
                ));

        Payment result = paymentService.createPayment(
                "test-key",
                request
        );

        assertSame(paymentCreatedByAnotherRequest, result);

        verify(paymentGateway, never())
                .createPayment(any());

        verify(paymentReservationService)
                .reserve("test-key", request);
    }

    @Test
    void shouldPropagateExceptionWhenGatewayFails() {
        Payment reservedPayment = Payment.create(
                "test-key",
                request.amount(),
                request.currency(),
                request.reference(),
                request.method()
        );

        when(paymentRepository.findByIdempotencyKey("test-key"))
                .thenReturn(Optional.empty());

        when(paymentReservationService.reserve("test-key", request))
                .thenReturn(reservedPayment);

        when(paymentGateway.createPayment(any()))
                .thenThrow(new RuntimeException("Gateway unavailable"));

        assertThrows(
                RuntimeException.class,
                () -> paymentService.createPayment("test-key", request)
        );

        verify(paymentGateway).createPayment(any());

        verify(paymentUpdateService, never())
                .updateFromGateway(any(), any());
    }

    @Test
    void shouldRejectNullGatewayResponse() {
        Payment reservedPayment = Payment.create(
                "test-key",
                request.amount(),
                request.currency(),
                request.reference(),
                request.method()
        );

        when(paymentRepository.findByIdempotencyKey("test-key"))
                .thenReturn(Optional.empty());

        when(paymentReservationService.reserve("test-key", request))
                .thenReturn(reservedPayment);

        when(paymentGateway.createPayment(any()))
                .thenReturn(null);

        assertThrows(
                IllegalStateException.class,
                () -> paymentService.createPayment("test-key", request)
        );

        verify(paymentGateway).createPayment(any());

        verify(paymentUpdateService, never())
                .updateFromGateway(any(), any());
    }

    @Test
    void shouldPropagateReservationFailureWithoutCallingGateway() {
        when(paymentRepository.findByIdempotencyKey("test-key"))
                .thenReturn(Optional.empty());

        when(paymentReservationService.reserve("test-key", request))
                .thenThrow(new RuntimeException("Database unavailable"));

        assertThrows(
                RuntimeException.class,
                () -> paymentService.createPayment("test-key", request)
        );

        verify(paymentReservationService)
                .reserve("test-key", request);

        verify(paymentGateway, never())
                .createPayment(any());

        verify(paymentUpdateService, never())
                .updateFromGateway(any(), any());
    }
    
    @Test
    void shouldReturnPaymentWhenIdExists() {
        UUID paymentId = UUID.randomUUID();

        Payment existingPayment = mock(Payment.class);

        when(paymentRepository.findById(paymentId))
                .thenReturn(Optional.of(existingPayment));

        Payment result = paymentService.getPaymentById(paymentId);

        assertSame(existingPayment, result);

        verify(paymentRepository).findById(paymentId);
    }

    @Test
    void shouldThrowPaymentNotFoundWhenIdDoesNotExist() {
        UUID paymentId = UUID.randomUUID();

        when(paymentRepository.findById(paymentId))
                .thenReturn(Optional.empty());

        assertThrows(
                PaymentNotFoundException.class,
                () -> paymentService.getPaymentById(paymentId)
        );

        verify(paymentRepository).findById(paymentId);
    }

}
