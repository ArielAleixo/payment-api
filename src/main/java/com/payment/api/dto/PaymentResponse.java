
package com.payment.api.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.payment.api.enums.PaymentStatus;

public record PaymentResponse(
        UUID id,
        String gatewayPaymentId,
        BigDecimal amount,
        String currency,
        String reference,
        String method,
        PaymentStatus status,
        String gatewayStatus,
        String environment,
        boolean simulated,
        String pixCode,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
