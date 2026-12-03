
package com.payment.api.gateway.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GatewayPaymentResponse(
        BigDecimal amount,
        String currency,
        String reference,
        String method,
        String id,
        String type,
        String status,
        String environment,
        boolean simulated,

        @JsonProperty("created_at")
        OffsetDateTime createdAt,

        @JsonProperty("pix_code")
        String pixCode
) {
}
