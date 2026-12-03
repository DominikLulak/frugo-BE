ALTER TABLE pallet
    ADD COLUMN shipment_id INTEGER;

UPDATE pallet p
SET shipment_id = si.shipment_id
    FROM shipment_item si
WHERE si.pallet_id = p.id
  AND p.shipment_id IS NULL;

ALTER TABLE pallet
    ADD CONSTRAINT fk_pallet_shipment
        FOREIGN KEY (shipment_id)
            REFERENCES shipment (id);

CREATE INDEX idx_pallet_shipment_id
    ON pallet (shipment_id);