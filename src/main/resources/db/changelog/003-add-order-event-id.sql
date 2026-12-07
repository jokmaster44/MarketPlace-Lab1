--liquibase formatted sql
--changeset cosmocats:003-add-order-event-id
ALTER TABLE customer_order ADD COLUMN event_id VARCHAR(36);
ALTER TABLE customer_order ADD CONSTRAINT uk_customer_order_event_id UNIQUE (event_id);
