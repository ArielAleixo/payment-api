
package com.payment.api.service;

import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payment.api.entity.Payment;
import com.payment.api.enums.PaymentStatus;
import com.payment.api.gateway.dto.GatewayPaymentResponse;
import com.payment.api.repository.PaymentRepository;

@Service
public class PaymentUpdateService {

    private final PaymentRepository paymentRepository;

    public PaymentUpdateService(
            PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment updateFromGateway(
            UUID paymentId,
            GatewayPaymentResponse response) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found: " + paymentId
                ));

        payment.setGatewayPaymentId(response.id());
        payment.setGatewayStatus(response.status());
        payment.setEnvironment(response.environment());
        payment.setSimulated(response.simulated());
        payment.setPixCode(response.pixCode());
        payment.setStatus(mapGatewayStatus(response.status()));

        return paymentRepository.save(payment);
    }

    private PaymentStatus mapGatewayStatus(String gatewayStatus) {

        if (gatewayStatus == null || gatewayStatus.isBlank()) {
            throw new IllegalArgumentException(
                    "Gateway returned an empty payment status"
            );
        }

        return switch (gatewayStatus.toLowerCase(Locale.ROOT)) {
            case "pending" -> PaymentStatus.PENDING;
            case "approved" -> PaymentStatus.APPROVED;
            case "declined" -> PaymentStatus.DECLINED;
            case "failed" -> PaymentStatus.FAILED;
            case "cancelled" -> PaymentStatus.CANCELLED;
            default -> throw new IllegalArgumentException(
                    "Unsupported gateway payment status: " + gatewayStatus
            );
        };
    }
}
