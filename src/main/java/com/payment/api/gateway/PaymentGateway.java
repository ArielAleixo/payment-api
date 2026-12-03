
package com.payment.api.gateway;

import com.payment.api.gateway.dto.GatewayPaymentRequest;
import com.payment.api.gateway.dto.GatewayPaymentResponse;

public interface PaymentGateway {

    GatewayPaymentResponse createPayment(
            GatewayPaymentRequest request
    );

}
