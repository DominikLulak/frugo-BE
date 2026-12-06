INSERT INTO permission (module_id, code, name, description)
SELECT id, 'SHIPMENT_PROCESS', 'Process shipments',
       'Pack and load shipment pallets'
FROM module
WHERE code = 'SHIPMENTS';

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r
CROSS JOIN permission p
WHERE r.code = 'ADMIN'
  AND p.code = 'SHIPMENT_PROCESS';

