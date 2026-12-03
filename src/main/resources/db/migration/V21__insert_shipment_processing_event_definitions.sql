INSERT INTO event_log_definition (code, name, description)
VALUES
    ('SHIPMENT_PALLET_PACKED', 'Shipment pallet packed', 'A pallet was confirmed as packed for its shipment.'),
    ('SHIPMENT_PALLET_LOADED', 'Shipment pallet loaded', 'A pallet was moved to a terminal location during loading.'),
    ('SHIPMENT_PACKING_COMPLETED', 'Shipment packing completed', 'All pallets in the shipment were packed and the shipment is ready for loading.')
ON CONFLICT (code) DO NOTHING;

UPDATE event_log_definition
SET description = 'A shipment was dispatched and its pallet stock moved to terminal locations.'
WHERE code = 'SHIPMENT_DISPATCHED';

UPDATE event_log_definition
SET description = 'A shipment was dispatched and its pallet stock moved to terminal locations.'
WHERE code = 'SHIPMENT_DISPATCHED';
