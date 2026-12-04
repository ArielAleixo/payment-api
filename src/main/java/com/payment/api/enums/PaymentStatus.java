
package com.payment.api.enums;

 /* Represents the internal lifecycle states of a payment.
 
 These values are used by the application to track
 payment processing and the result returned by the gateway.*/
public enum PaymentStatus {

    // Payment was reserved locally and is awaiting gateway processing.
    PROCESSING,
    // Gateway received the payment but has not reached a final decision.
    PENDING,
    // Payment was successfully approved.
    APPROVED,
    // Payment was explicitly declined by the gateway.
    DECLINED,
    // Payment processing failed.
    FAILED,
    // Payment was cancelled.
    CANCELLED
}
