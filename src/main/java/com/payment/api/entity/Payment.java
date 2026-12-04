
package com.payment.api.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import com.payment.api.enums.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

 /* JPA entity representing a payment stored in the database.
 
 Stores payment information, gateway data, idempotency information,
 processing status and audit timestamps.*/

@Entity
@Table(
    name = "payments",
    uniqueConstraints = {
        // Prevents multiple local payments from referencing the same gateway payment.
        @UniqueConstraint(
            name = "uk_payment_gateway_id",
            columnNames = "gateway_payment_id"
        )
    }
)
public class Payment {

    // Internal payment identifier, automatically generated as a UUID.
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Identifier assigned to the payment by the external gateway.
    @Column(name = "gateway_payment_id", length = 100)
    private String gatewayPaymentId;

    // Client-provided key used to identify repeated payment requests.
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    // Monetary amount stored with up to 19 digits and 4 decimal places.
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    // Three-letter currency code, such as BRL or USD.
    @Column(nullable = false, length = 3)
    private String currency;

    // Business reference associated with the payment.
    @Column(nullable = false, length = 100)
    private String reference;

    // Payment method requested by the client.
    @Column(nullable = false, length = 30)
    private String method;

    // Internal payment status stored as its enum name.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    // Original status returned by the external gateway.
    @Column(name = "gateway_status", length = 30)
    private String gatewayStatus;

    // Environment reported by the gateway, such as staging.
    @Column(length = 30)
    private String environment;

    // Indicates whether the gateway simulated this payment.
    @Column(nullable = false)
    private boolean simulated;

    // Optional Pix payment code returned by the gateway.
    @Column(name = "pix_code", columnDefinition = "TEXT")
    private String pixCode;

    // Timestamp indicating when the payment was first persisted.
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    // Timestamp updated whenever the payment is modified.
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

     /* Protected no-argument constructor required by JPA.
     
     Application code should use the create() factory method.*/
    
    protected Payment() {
        // Required by JPA
    }

     /* Factory method responsible for creating a new payment.
     
     Initializes the payment with PROCESSING status because
     the external gateway has not yet returned its final result.*/
    public static Payment create(
            String idempotencyKey,
            BigDecimal amount,
            String currency,
            String reference,
            String method) {

        Payment payment = new Payment();

        payment.setIdempotencyKey(idempotencyKey);
        payment.setAmount(amount);
        payment.setCurrency(currency);
        payment.setReference(reference);
        payment.setMethod(method);

        // A newly reserved payment starts in the processing state.
        payment.setStatus(PaymentStatus.PROCESSING);

        // The payment has not yet been confirmed as simulated by the gateway.
        payment.setSimulated(false);

        return payment;
    }

     /* JPA lifecycle callback executed before the entity is inserted.
     
     Initializes both timestamps using UTC to ensure consistent
     date and time storage across environments.*/
    
    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        this.createdAt = now;
        this.updatedAt = now;
    }

     /* JPA lifecycle callback executed before an entity update.
     
     Refreshes the updatedAt timestamp using UTC.*/
    
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public String getGatewayPaymentId() {
        return gatewayPaymentId;
    }

    public void setGatewayPaymentId(String gatewayPaymentId) {
        this.gatewayPaymentId = gatewayPaymentId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public String getGatewayStatus() {
        return gatewayStatus;
    }

    public void setGatewayStatus(String gatewayStatus) {
        this.gatewayStatus = gatewayStatus;
    }

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public void setSimulated(boolean simulated) {
        this.simulated = simulated;
    }

    public String getPixCode() {
        return pixCode;
    }

    public void setPixCode(String pixCode) {
        this.pixCode = pixCode;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
