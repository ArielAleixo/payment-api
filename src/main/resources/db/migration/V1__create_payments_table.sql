
CREATE TABLE payments (
    id UUID PRIMARY KEY,

    gateway_payment_id VARCHAR(100),

    amount NUMERIC(19, 4) NOT NULL,

    currency VARCHAR(3) NOT NULL,

    reference VARCHAR(100) NOT NULL,

    method VARCHAR(30) NOT NULL,

    status VARCHAR(20) NOT NULL,

    gateway_status VARCHAR(30),

    environment VARCHAR(30),

    simulated BOOLEAN NOT NULL DEFAULT FALSE,

    pix_code TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT uk_payment_gateway_id
        UNIQUE (gateway_payment_id)
);

CREATE INDEX idx_payments_reference
    ON payments (reference);

CREATE INDEX idx_payments_status
    ON payments (status);

CREATE INDEX idx_payments_created_at
    ON payments (created_at);
