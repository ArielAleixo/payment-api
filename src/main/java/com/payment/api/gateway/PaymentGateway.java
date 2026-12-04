
package com.payment.api.gateway;

import com.payment.api.gateway.dto.GatewayPaymentRequest;
import com.payment.api.gateway.dto.GatewayPaymentResponse;

/* Defines the contract for payment gateway integrations.

Application services depend on this interface rather than
a specific gateway implementation, keeping business logic
independent from external payment providers.*/

public interface PaymentGateway {
	
     /*Sends a payment creation request to the configured gateway
     and returns the gateway response.
     
     @param request payment information required by the gateway
     @return response containing the gateway payment information*/

    GatewayPaymentResponse createPayment(
            GatewayPaymentRequest request
    );

}
