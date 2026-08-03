ALTER TABLE notification_queue_items
    ADD COLUMN sent_at TIMESTAMP(6),
    ADD COLUMN last_error_code VARCHAR(50);
