
package com.payment.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.payment.api.dto.CreatePaymentRequest;
import com.payment.api.entity.Payment;
import com.payment.api.gateway.PaymentGateway;
import com.payment.api.gateway.dto.GatewayPaymentResponse;
import com.payment.api.repository.PaymentRepository;

@SpringBootTest
@ActiveProfiles("test")
class PaymentConcurrencyIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @MockitoBean
    private PaymentGateway paymentGateway;

    @BeforeEach
    void cleanDatabase() {
        paymentRepository.deleteAll();
    }

    @Test
    void shouldCreateOnlyOnePaymentWhenTwoRequestsUseSameIdempotencyKey()
            throws Exception {

        String idempotencyKey = "concurrent-test-key-001";

        CreatePaymentRequest request = new CreatePaymentRequest(
                new BigDecimal("42.75"),
                "BRL",
                "concurrent-test-reference",
                "PIX"
        );

        GatewayPaymentResponse gatewayResponse = new GatewayPaymentResponse(
                new BigDecimal("42.75"),
                "BRL",
                "concurrent-test-reference",
                "PIX",
                "gateway-concurrent-001",
                "PIX",
                "pending",
                "test",
                true,
                OffsetDateTime.now(),
                "test-pix-code"
        );

        org.mockito.Mockito.when(
                paymentGateway.createPayment(
                        org.mockito.ArgumentMatchers.any()
                )
        ).thenReturn(gatewayResponse);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Payment> firstRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }
                return paymentService.createPayment(idempotencyKey, request);
            });

            Future<Payment> secondRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }
                return paymentService.createPayment(idempotencyKey, request);
            });

            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Requests did not get ready");
            }

            start.countDown();

            Payment firstPayment = firstRequest.get(30, TimeUnit.SECONDS);
            Payment secondPayment = secondRequest.get(30, TimeUnit.SECONDS);

            assertNotNull(firstPayment);
            assertNotNull(secondPayment);

            assertEquals(firstPayment.getId(), secondPayment.getId());

            assertEquals(
                    1,
                    paymentRepository.findAll().stream()
                            .filter(payment -> idempotencyKey.equals(
                                    payment.getIdempotencyKey()))
                            .count()
            );

            verify(paymentGateway, times(1))
                    .createPayment(org.mockito.ArgumentMatchers.any());

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
