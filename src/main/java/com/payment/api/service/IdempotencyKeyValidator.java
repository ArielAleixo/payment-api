package com.payment.api.service;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.payment.api.exception.InvalidIdempotencyKeyException;

@Component
public class IdempotencyKeyValidator {

    private static final int MAX_LENGTH = 100;

    public void validate(String idempotencyKey) {

        if (!StringUtils.hasText(idempotencyKey)) {
            throw new InvalidIdempotencyKeyException(
                "Idempotency-Key header is required"
            );
        }

        if (idempotencyKey.length() > MAX_LENGTH) {
            throw new InvalidIdempotencyKeyException(
                "Idempotency-Key must have at most 100 characters"
            );
        }
    }
}