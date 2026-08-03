CREATE TABLE inbound_event_receipts (
    id BIGSERIAL PRIMARY KEY,
    channel VARCHAR(30) NOT NULL,
    external_event_id VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_inbound_event_receipt UNIQUE (channel, external_event_id),
    CONSTRAINT ck_inbound_event_status CHECK (status IN ('PROCESSING', 'COMPLETED', 'FAILED'))
);
