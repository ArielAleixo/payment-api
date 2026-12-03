
package com.payment.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.payment.api.entity.Payment;
import com.payment.api.enums.PaymentStatus;
import com.payment.api.exception.PaymentNotFoundException;
import com.payment.api.service.PaymentService;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    private Payment createTestPayment() {
        Payment payment = Payment.create(
                "test-idempotency-key",
                new BigDecimal("42.75"),
                "BRL",
                "PAYMENT-TEST-001",
                "PIX"
        );

        payment.setGatewayPaymentId("gateway-test-123");
        payment.setStatus(PaymentStatus.PENDING);
        payment.setGatewayStatus("pending");
        payment.setEnvironment("staging");
        payment.setSimulated(true);
        payment.setPixCode("SIMULATED_PIX_CODE");

        return payment;
    }

    @Test
    void shouldCreatePaymentSuccessfully() throws Exception {
        Payment payment = createTestPayment();

        when(paymentService.createPayment(
                eq("test-idempotency-key"),
                any()
        )).thenReturn(payment);

        mockMvc.perform(post("/api/payments")
                .header("Idempotency-Key", "test-idempotency-key")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "amount": 42.75,
                            "currency": "BRL",
                            "reference": "PAYMENT-TEST-001",
                            "method": "PIX"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gatewayPaymentId")
                        .value("gateway-test-123"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amount").value(42.75));
    }

    @Test
    void shouldRejectPaymentWithoutIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "amount": 42.75,
                            "currency": "BRL",
                            "reference": "PAYMENT-TEST-001",
                            "method": "PIX"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectPaymentWithInvalidAmount() throws Exception {
        mockMvc.perform(post("/api/payments")
                .header("Idempotency-Key", "test-idempotency-key")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "amount": 0,
                            "currency": "BRL",
                            "reference": "PAYMENT-TEST-001",
                            "method": "PIX"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldGetPaymentSuccessfully() throws Exception {
        UUID paymentId = UUID.randomUUID();
        Payment payment = createTestPayment();

        when(paymentService.getPaymentById(paymentId))
                .thenReturn(payment);

        mockMvc.perform(get("/api/payments/{id}", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gatewayPaymentId")
                        .value("gateway-test-123"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.currency").value("BRL"));
    }

    @Test
    void shouldReturnNotFoundWhenPaymentDoesNotExist() throws Exception {
        UUID paymentId = UUID.randomUUID();

        when(paymentService.getPaymentById(paymentId))
                .thenThrow(new PaymentNotFoundException(
                        "Payment not found: " + paymentId
                ));

        mockMvc.perform(get("/api/payments/{id}", paymentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectInvalidPaymentId() throws Exception {
        mockMvc.perform(get("/api/payments/123-invalid"))
                .andExpect(status().isBadRequest());
    }
}
