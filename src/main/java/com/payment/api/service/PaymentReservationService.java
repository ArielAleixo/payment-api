
package com.payment.api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payment.api.dto.CreatePaymentRequest;
import com.payment.api.entity.Payment;
import com.payment.api.repository.PaymentRepository;

@Service
public class PaymentReservationService {

    private final PaymentRepository paymentRepository;

    public PaymentReservationService(
            PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment reserve(
            String idempotencyKey,
            CreatePaymentRequest request) {

        Payment payment = Payment.create(
                idempotencyKey,
                request.amount(),
                request.currency(),
                request.reference(),
                request.method()
        );

        return paymentRepository.saveAndFlush(payment);
    }
}
