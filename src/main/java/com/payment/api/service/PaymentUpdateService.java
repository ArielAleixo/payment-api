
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
    
     /* Updates a locally stored payment using the response received
     from the external payment gateway.
     
     The operation runs inside a database transaction to ensure
     that the payment update is handled consistently.*/

    @Transactional
    public Payment updateFromGateway(
            UUID paymentId,
            GatewayPaymentResponse response) {

    	/* Retrieve the payment previously reserved in the database.
        If it does not exist, the update cannot be performed.*/
    	
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found: " + paymentId
                ));

        // Synchronize the local payment with the gateway response.
        payment.setGatewayPaymentId(response.id());
        payment.setGatewayStatus(response.status());
        payment.setEnvironment(response.environment());
        payment.setSimulated(response.simulated());
        payment.setPixCode(response.pixCode());
        
        // Convert the gateway status into the application's internal status.
        payment.setStatus(mapGatewayStatus(response.status()));

        // Persist the updated payment.
        return paymentRepository.save(payment);
    }
    
     /* Maps the gateway-specific payment status to the internal
     PaymentStatus enum used by the application.
     
     Locale.ROOT ensures consistent case conversion regardless
     of the machine's default locale.*/

    private PaymentStatus mapGatewayStatus(String gatewayStatus) {

    	// An empty status cannot be safely interpreted.
    	if (gatewayStatus == null || gatewayStatus.isBlank()) {
            throw new IllegalArgumentException(
                    "Gateway returned an empty payment status"
            );
        }

    	// Only explicitly supported gateway statuses are accepted.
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
