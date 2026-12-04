
package com.payment.api.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.payment.api.dto.CreatePaymentRequest;
import com.payment.api.dto.PaymentResponse;
import com.payment.api.entity.Payment;
import com.payment.api.service.PaymentService;

import jakarta.validation.Valid;


 /* REST controller responsible for exposing payment operations.
 
 The controller handles HTTP requests and delegates business
 operations to PaymentService.*/

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
    
     /*Creates a payment using the supplied idempotency key.
     
     @Valid triggers Bean Validation on the request DTO before
     the service processes the payment.
     
     The idempotency key allows clients to safely retry requests
     without creating duplicate payments.*/

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request) {

        Payment payment = paymentService.createPayment(
                idempotencyKey,
                request
        );

        return ResponseEntity.ok(toResponse(payment));
    }
    
    
     /*Retrieves an existing payment by its UUID.
     
     If the payment does not exist, PaymentService is responsible
     for raising the appropriate exception.*/

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(
            @PathVariable("id") UUID id) {

        Payment payment = paymentService.getPaymentById(id);

        return ResponseEntity.ok(toResponse(payment));
    }
    
    
     /*Converts the persistence entity into the API response DTO.
     
     This prevents the internal Payment entity from being exposed
     directly through the REST API.*/

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getGatewayPaymentId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getReference(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getGatewayStatus(),
                payment.getEnvironment(),
                payment.isSimulated(),
                payment.getPixCode(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}
