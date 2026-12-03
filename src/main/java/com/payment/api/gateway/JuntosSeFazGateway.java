
package com.payment.api.gateway;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.payment.api.exception.PaymentGatewayException;
import com.payment.api.gateway.dto.GatewayPaymentRequest;
import com.payment.api.gateway.dto.GatewayPaymentResponse;

@Component
public class JuntosSeFazGateway implements PaymentGateway {

    private final RestClient restClient;

    public JuntosSeFazGateway(
            @Qualifier("juntosSeFazRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public GatewayPaymentResponse createPayment(
            GatewayPaymentRequest request) {

        try {
            return restClient.post()
                    .uri("/payments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(GatewayPaymentResponse.class);

        } catch (RestClientException exception) {
            throw new PaymentGatewayException(
                    "Unable to communicate with Juntos Se Faz payment gateway",
                    exception);
        }
    }
}
