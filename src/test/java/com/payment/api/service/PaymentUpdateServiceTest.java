
package com.payment.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.payment.api.entity.Payment;
import com.payment.api.enums.PaymentStatus;
import com.payment.api.gateway.dto.GatewayPaymentResponse;
import com.payment.api.repository.PaymentRepository;

class PaymentUpdateServiceTest {

    private PaymentRepository paymentRepository;
    private PaymentUpdateService paymentUpdateService;

    private UUID paymentId;
    private Payment payment;

    @BeforeEach
    void setUp() {
        paymentRepository = org.mockito.Mockito.mock(PaymentRepository.class);

        paymentUpdateService = new PaymentUpdateService(
                paymentRepository
        );

        paymentId = UUID.randomUUID();

        payment = Payment.create(
                "test-key",
                new BigDecimal("42.75"),
                "BRL",
                "PAYMENT-TEST-001",
                "PIX"
        );

        when(paymentRepository.findById(paymentId))
                .thenReturn(Optional.of(payment));
    }

    private GatewayPaymentResponse response(String status) {
        return new GatewayPaymentResponse(
                new BigDecimal("42.75"),
                "BRL",
                "PAYMENT-TEST-001",
                "PIX",
                "gateway-test-123",
                "pix",
                status,
                "staging",
                true,
                null,
                "SIMULATED_PIX_CODE"
        );
    }

    @Test
    void shouldUpdatePaymentWithPendingStatus() {
        GatewayPaymentResponse gatewayResponse = response("pending");

        when(paymentRepository.save(payment)).thenReturn(payment);

        Payment result = paymentUpdateService.updateFromGateway(
                paymentId,
                gatewayResponse
        );

        assertEquals(PaymentStatus.PENDING, result.getStatus());
        assertEquals("gateway-test-123", result.getGatewayPaymentId());
        assertEquals("pending", result.getGatewayStatus());
        assertEquals("staging", result.getEnvironment());
        assertEquals(true, result.isSimulated());
        assertEquals("SIMULATED_PIX_CODE", result.getPixCode());

        verify(paymentRepository).save(payment);
    }

    @Test
    void shouldMapApprovedStatus() {
        assertStatusMapping("approved", PaymentStatus.APPROVED);
    }

    @Test
    void shouldMapDeclinedStatus() {
        assertStatusMapping("declined", PaymentStatus.DECLINED);
    }

    @Test
    void shouldMapFailedStatus() {
        assertStatusMapping("failed", PaymentStatus.FAILED);
    }

    @Test
    void shouldMapCancelledStatus() {
        assertStatusMapping("cancelled", PaymentStatus.CANCELLED);
    }

    @Test
    void shouldAcceptStatusRegardlessOfLetterCase() {
        GatewayPaymentResponse gatewayResponse = response("PENDING");

        when(paymentRepository.save(payment)).thenReturn(payment);

        Payment result = paymentUpdateService.updateFromGateway(
                paymentId,
                gatewayResponse
        );

        assertEquals(PaymentStatus.PENDING, result.getStatus());
    }

    @Test
    void shouldRejectEmptyGatewayStatus() {
        GatewayPaymentResponse gatewayResponse = response(" ");

        assertThrows(
                IllegalArgumentException.class,
                () -> paymentUpdateService.updateFromGateway(
                        paymentId,
                        gatewayResponse
                )
        );
    }

    @Test
    void shouldRejectUnsupportedGatewayStatus() {
        GatewayPaymentResponse gatewayResponse = response("processing");

        assertThrows(
                IllegalArgumentException.class,
                () -> paymentUpdateService.updateFromGateway(
                        paymentId,
                        gatewayResponse
                )
        );
    }

    @Test
    void shouldRejectUpdateWhenPaymentDoesNotExist() {
        UUID unknownId = UUID.randomUUID();

        when(paymentRepository.findById(unknownId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> paymentUpdateService.updateFromGateway(
                        unknownId,
                        response("pending")
                )
        );
    }

    private void assertStatusMapping(
            String gatewayStatus,
            PaymentStatus expectedStatus) {

        when(paymentRepository.save(payment)).thenReturn(payment);

        Payment result = paymentUpdateService.updateFromGateway(
                paymentId,
                response(gatewayStatus)
        );

        assertEquals(expectedStatus, result.getStatus());
    }
}
