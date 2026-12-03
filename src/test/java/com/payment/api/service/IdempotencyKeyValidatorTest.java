package com.payment.api.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.payment.api.exception.InvalidIdempotencyKeyException;

class IdempotencyKeyValidatorTest {

    private IdempotencyKeyValidator validator;

    @BeforeEach
    void setUp() {
        validator = new IdempotencyKeyValidator();
    }

    @Test
    void shouldAcceptValidIdempotencyKey() {
        assertDoesNotThrow(
            () -> validator.validate("payment-request-123")
        );
    }

    @Test
    void shouldRejectNullIdempotencyKey() {
        assertThrows(
            InvalidIdempotencyKeyException.class,
            () -> validator.validate(null)
        );
    }

    @Test
    void shouldRejectEmptyIdempotencyKey() {
        assertThrows(
            InvalidIdempotencyKeyException.class,
            () -> validator.validate("")
        );
    }

    @Test
    void shouldRejectBlankIdempotencyKey() {
        assertThrows(
            InvalidIdempotencyKeyException.class,
            () -> validator.validate("   ")
        );
    }

    @Test
    void shouldRejectIdempotencyKeyLongerThan100Characters() {
        String key = "A".repeat(101);

        assertThrows(
            InvalidIdempotencyKeyException.class,
            () -> validator.validate(key)
        );
    }

    @Test
    void shouldAcceptIdempotencyKeyWithExactly100Characters() {
        String key = "A".repeat(100);

        assertDoesNotThrow(
            () -> validator.validate(key)
        );
    }
}