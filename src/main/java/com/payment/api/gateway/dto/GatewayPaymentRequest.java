
package com.payment.api.gateway.dto;

import java.math.BigDecimal;

public record GatewayPaymentRequest(
        BigDecimal amount,
        String currency,
        String reference,
        String method
) {
}
