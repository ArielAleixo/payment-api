
package com.payment.api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payment.api.dto.CreatePaymentRequest;
import com.payment.api.entity.Payment;
import com.payment.api.repository.PaymentRepository;


 /*Responsible for reserving a payment in the database
 before the external payment gateway is called.*/

@Service
public class PaymentReservationService {

    private final PaymentRepository paymentRepository;

    public PaymentReservationService(
            PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }
    
     /* Creates and persists the initial payment record.
     
     The transaction ensures that the reservation operation
     is executed within a database transaction.
     
     The unique idempotency key constraint in the database
     protects against concurrent requests attempting to
     reserve the same payment more than once.*/

    @Transactional
    public Payment reserve(
            String idempotencyKey,
            CreatePaymentRequest request) {

    	// Creates a payment with its initial status and request data.
        Payment payment = Payment.create(
                idempotencyKey,
                request.amount(),
                request.currency(),
                request.reference(),
                request.method()
        );

         /* Persists the payment and immediately flushes the changes
         to the database.
         
         This allows database constraint violations, such as a
         duplicated idempotency key, to be detected at this point.*/
        
        return paymentRepository.saveAndFlush(payment);
    }
}
