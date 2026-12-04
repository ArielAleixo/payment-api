
package com.payment.api.gateway;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.payment.api.exception.PaymentGatewayException;
import com.payment.api.gateway.dto.GatewayPaymentRequest;
import com.payment.api.gateway.dto.GatewayPaymentResponse;

 /* Implementation of the PaymentGateway port.
 
 Responsible for communicating with the external Juntos Se Faz
 payment gateway through HTTP requests.*/

@Component
public class JuntosSeFazGateway implements PaymentGateway {

    private final RestClient restClient;

    public JuntosSeFazGateway(
            @Qualifier("juntosSeFazRestClient") RestClient restClient) {
        this.restClient = restClient;
    }
    
     /*Sends a payment creation request to the external gateway
     and converts the HTTP response into a GatewayPaymentResponse.*/

    @Override
    public GatewayPaymentResponse createPayment(
            GatewayPaymentRequest request) {

    	try {
            return restClient.post()
                    // Gateway endpoint responsible for creating payments.
                    .uri("/payments")
                    // The request body is sent as JSON.
                    .contentType(MediaType.APPLICATION_JSON)
                    // Serialize the payment request into the HTTP body.
                    .body(request)
                    // Execute the HTTP request and handle unsuccessful responses.
                    .retrieve()
                    // Deserialize the response body into the gateway DTO.
                    .body(GatewayPaymentResponse.class);

        } catch (RestClientException exception) {
        	
        	/* Convert Spring HTTP client errors into an application-specific
            exception, keeping the original cause for troubleshooting.*/
            throw new PaymentGatewayException(
                    "Unable to communicate with Juntos Se Faz payment gateway",
                    exception);
        }
    }
}
