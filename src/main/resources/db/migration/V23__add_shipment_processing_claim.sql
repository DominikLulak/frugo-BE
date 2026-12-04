ALTER TABLE shipment
    ADD COLUMN processing_employee_id INTEGER,
    ADD COLUMN processing_lock_expires_at TIMESTAMP;

ALTER TABLE shipment
    ADD CONSTRAINT fk_shipment_processing_employee
        FOREIGN KEY (processing_employee_id)
            REFERENCES employee (id)
            ON DELETE SET NULL;

CREATE INDEX idx_shipment_processing_claim
    ON shipment (status_id, processing_employee_id, processing_lock_expires_at);
