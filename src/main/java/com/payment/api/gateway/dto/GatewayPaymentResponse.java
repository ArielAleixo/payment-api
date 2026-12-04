
package com.payment.api.gateway.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

 /* Data Transfer Object (DTO) representing the response
 returned by the external payment gateway.
 
 Contains payment information and gateway-specific metadata
 received after a payment creation request.*/

public record GatewayPaymentResponse(
        // Payment amount returned by the gateway.
        BigDecimal amount,
        // Currency associated with the payment.
        String currency,
        // Business reference associated with the payment.
        String reference,
        // Payment method used by the gateway.
        String method,
        // Unique identifier assigned to the payment by the gateway.
        String id,
        // Type of payment returned by the gateway.
        String type,
        // Current payment status reported by the gateway.
        String status,
        // Environment in which the payment was processed (e.g. staging).
        String environment,
        // Indicates whether the payment was simulated by the gateway.
        boolean simulated,
        // Maps the JSON property "created_at" to the Java field createdAt.
        @JsonProperty("created_at")
        OffsetDateTime createdAt,
        // Maps the JSON property "pix_code" to the Java field pixCode.
        @JsonProperty("pix_code")
        String pixCode

) {
}
