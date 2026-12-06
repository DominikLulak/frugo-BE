ALTER TABLE orders
    ADD COLUMN picking_employee_id INTEGER,
    ADD COLUMN picking_lock_expires_at TIMESTAMP;

ALTER TABLE orders
    ADD CONSTRAINT fk_orders_picking_employee
        FOREIGN KEY (picking_employee_id)
            REFERENCES employee (id)
            ON DELETE SET NULL;

CREATE INDEX idx_orders_picking_claim
    ON orders (status_id, picking_employee_id, picking_lock_expires_at);
