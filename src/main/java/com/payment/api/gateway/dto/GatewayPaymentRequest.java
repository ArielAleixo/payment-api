
package com.payment.api.gateway.dto;

import java.math.BigDecimal;

 /* Data Transfer Object (DTO) representing the payment information
 sent to the external payment gateway.
 
 A Java record provides an immutable data structure with
 automatically generated constructor and accessor methods.*/

public record GatewayPaymentRequest(
		// Payment amount, using BigDecimal to preserve decimal precision.
        BigDecimal amount,
        // Three-letter currency code, such as BRL or USD.
        String currency,
        // Reference used to identify the payment in the business context.
        String reference,
        // Payment method accepted by the external gateway.
        String method
) {
}
