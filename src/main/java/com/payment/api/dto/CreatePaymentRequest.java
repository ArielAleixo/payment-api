
package com.payment.api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreatePaymentRequest(

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    @Digits(integer = 15, fraction = 4,
            message = "Amount must have at most 4 decimal places")
    BigDecimal amount,

    @NotBlank(message = "Currency is required")
    @Pattern(regexp = "^[A-Z]{3}$",
            message = "Currency must contain 3 uppercase letters")
    String currency,

    @NotBlank(message = "Reference is required")
    @Size(max = 100,
            message = "Reference must have at most 100 characters")
    String reference,

    @NotBlank(message = "Payment method is required")
    @Size(max = 30,
            message = "Payment method must have at most 30 characters")
    String method
) {
}
