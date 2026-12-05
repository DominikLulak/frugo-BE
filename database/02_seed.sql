INSERT INTO category (name, code) VALUES
    ('Fruit', 'FRT'),
    ('Vegetable', 'VEG'),
    ('Herbs', 'HER');

INSERT INTO status (code, name, description) VALUES
    ('ENTERED', 'Entered', 'Newly created record'),
    ('RELEASED', 'Released', 'Ready  to process'),
    ('BLOCKED', 'Blocked', 'Task is blocked'),
    ('COMPLETED', 'Completed', 'Completed by expedition'),
    ('CANCELLED', 'Cancelled', 'Cancelled record'),
    ('FINISHED', 'Finished', 'Successfully finished record');

INSERT INTO shift (code, description) VALUES
    ('MORNING', 'Morning shift');

INSERT INTO warehouse (code, name, description) VALUES
    ('MAIN', 'Main warehouse', 'Main FRUGO warehouse');

INSERT INTO sector_type (code, name, description) VALUES
    ('SPEC', 'Special', 'Special locations');

INSERT INTO department (name, code, description) VALUES
    ('Administration', 'ADM', 'Administrative staff');

INSERT INTO module (code, name) VALUES
    ('CUSTOMERS', 'Customers'),
    ('EMPLOYEES', 'Employees'),
    ('PRODUCTS', 'Products'),
    ('WAREHOUSES', 'Warehouses'),
    ('ORDERS', 'Orders'),
    ('SHIPMENTS', 'Shipments'),
    ('STOCKS', 'Stocks'),
    ('PURCHASE_ORDERS', 'Purchase orders'),
    ('DEPARTMENTS', 'Departments'),
    ('SUPPLIERS', 'Suppliers'),
    ('REFERENCE_DATA', 'Reference data'),
    ('ROLES', 'Roles'),
    ('MODULES', 'Modules'),
    ('USERS', 'Users'),
    ('EVENTS', 'Events');

INSERT INTO role (code, name) VALUES
    ('GOD', 'System administrator');

INSERT INTO eti_sequence (description, code, last_number) VALUES
    ('Warehouse item ETI number', 'WAREHOUSE_ITEM', 1),
    ('Pallet ETI number', 'PALLET', 1);

INSERT INTO stock_movement_definition (code, name, description) VALUES
    ('RECEIVE', 'Material receive', 'New warehouse item received into a warehouse'),
    ('RELOCATE', 'Material relocation', 'Complete warehouse item moved between locations'),
    ('PICK', 'Material picking', 'Warehouse item moved from storage to the picking area and assigned to a pallet'),
    ('SPLIT', 'Material splitting', 'Part of a warehouse item separated into a newly created warehouse item');

INSERT INTO event_log_definition (code, name, description) VALUES
    ('ORDER_CREATED', 'Order created', 'A new customer order was created.'),
    ('ORDER_UPDATED', 'Order updated', 'An existing customer order was modified.'),
    ('ORDER_RELEASED', 'Order released', 'A customer order was released for processing.'),
    ('ORDER_STATUS_CHANGED', 'Order status changed', 'The status of a customer order was changed.'),
    ('ORDER_PICKING_COMPLETED', 'Order picking completed', 'Picking process for a customer order was completed.'),
    ('PURCHASE_ORDER_CREATED', 'Purchase order created', 'A new purchase order was created.'),
    ('PURCHASE_ORDER_UPDATED', 'Purchase order updated', 'An existing purchase order was modified.'),
    ('PURCHASE_ORDER_STATUS_CHANGED', 'Purchase order status changed', 'The status of a purchase order was changed.'),
    ('PURCHASE_ORDER_RECEIVED', 'Purchase order received', 'Material was received against a purchase order.'),
    ('PURCHASE_ORDER_RECEIVING_STARTED', 'Purchase order receiving started', 'Receiving process for a purchase order was started.'),
    ('SHIPMENT_CREATED', 'Shipment created', 'A new shipment was created.'),
    ('SHIPMENT_UPDATED', 'Shipment updated', 'An existing shipment was modified.'),
    ('SHIPMENT_COMPLETED', 'Shipment completed', 'A shipment was prepared and completed.'),
    ('EMPLOYEE_CREATED', 'Employee created', 'A new employee was created.'),
    ('EMPLOYEE_UPDATED', 'Employee updated', 'Employee information was modified.'),
    ('ROLE_CREATED', 'Role created', 'A new system role was created.'),
    ('ROLE_UPDATED', 'Role updated', 'A system role was modified.'),
    ('PRODUCT_CREATED', 'Product created', 'A new product was created.'),
    ('PRODUCT_UPDATED', 'Product updated', 'An existing product was modified.'),
    ('CUSTOMER_CREATED', 'Customer created', 'A new customer was created.'),
    ('CUSTOMER_UPDATED', 'Customer updated', 'An existing customer was modified.'),
    ('WAREHOUSE_CREATED', 'Warehouse created', 'A new warehouse was created.'),
    ('WAREHOUSE_UPDATED', 'Warehouse updated', 'An existing warehouse was modified.'),
    ('LOCATION_CREATED', 'Location created', 'A new warehouse location was created.'),
    ('LOCATION_UPDATED', 'Location updated', 'An existing warehouse location was modified.'),
    ('WAREHOUSE_ITEM_RELOCATED', 'Warehouse item relocated', 'A warehouse item was moved from one location to another.'),
    ('WAREHOUSE_ITEM_SPLIT', 'Warehouse item split', 'A warehouse item was split and a new ETI was created.'),
    ('PALLET_RELOCATED', 'Pallet relocated', 'A pallet and its contents were moved to another location.'),
    ('EMPLOYEE_LOGIN_CREATED', 'Employee login created', 'Login credentials were created for an employee.'),
    ('EMPLOYEE_LOGIN_DELETED', 'Employee login deleted', 'Login credentials were deleted for an employee.'),
    ('EMPLOYEE_STATUS_CHANGED', 'Employee status changed', 'An employee was activated or deactivated.'),
    ('CUSTOMER_CONTACT_CREATED', 'Customer contact created', 'A new customer contact was created.'),
    ('CUSTOMER_CONTACT_UPDATED', 'Customer contact updated', 'An existing customer contact was modified.'),
    ('CUSTOMER_CONTACT_DELETED', 'Customer contact deleted', 'A customer contact was deleted.'),
    ('DEPARTMENT_CREATED', 'Department created', 'A new department was created.'),
    ('DEPARTMENT_UPDATED', 'Department updated', 'An existing department was modified.'),
    ('JOB_POSITION_CREATED', 'Job position created', 'A new job position was created.'),
    ('JOB_POSITION_UPDATED', 'Job position updated', 'An existing job position was modified.'),
    ('PRODUCT_STATUS_CHANGED', 'Product status changed', 'The sales status of a product was changed.'),
    ('MODULE_CREATED', 'Module created', 'A new system module was created.'),
    ('MODULE_UPDATED', 'Module updated', 'An existing system module was modified.'),
    ('PERMISSION_CREATED', 'Permission created', 'A new system permission was created.'),
    ('PERMISSION_UPDATED', 'Permission updated', 'An existing system permission was modified.'),
    ('ROLE_PERMISSION_ADDED', 'Role permission added', 'A permission was assigned to a role.'),
    ('ROLE_PERMISSION_REMOVED', 'Role permission removed', 'A permission was removed from a role.'),
    ('USER_ROLE_ADDED', 'User role added', 'A role was assigned to an employee login.'),
    ('USER_ROLE_REMOVED', 'User role removed', 'A role was removed from an employee login.'),
    ('COUNTRY_CREATED', 'Country created', 'A new country was created.'),
    ('COUNTRY_UPDATED', 'Country updated', 'An existing country was modified.'),
    ('PACKAGING_CREATED', 'Packaging created', 'A new packaging type was created.'),
    ('PACKAGING_UPDATED', 'Packaging updated', 'An existing packaging type was modified.'),
    ('SHIFT_CREATED', 'Shift created', 'A new employee shift was created.'),
    ('SHIFT_UPDATED', 'Shift updated', 'An existing employee shift was modified.'),
    ('SECTOR_TYPE_CREATED', 'Sector type created', 'A new warehouse sector type was created.'),
    ('SECTOR_TYPE_UPDATED', 'Sector type updated', 'An existing warehouse sector type was modified.'),
    ('WAREHOUSE_SECTOR_CREATED', 'Warehouse sector created', 'A new sector was created in a warehouse.'),
    ('WAREHOUSE_SECTOR_UPDATED', 'Warehouse sector updated', 'An existing warehouse sector was modified.'),
    ('ORDER_ITEM_PICKED', 'Order item picked', 'An order item quantity was picked from warehouse stock.'),
    ('PICKING_PALLET_CREATED', 'Picking pallet created', 'A picking pallet was created for an order.'),
    ('PICKING_PALLET_CLOSED', 'Picking pallet closed', 'A picking pallet was closed and assigned to its shipment.'),
    ('SHIPMENT_PALLET_PACKED', 'Shipment pallet packed', 'A pallet was confirmed as packed for its shipment.'),
    ('SHIPMENT_PALLET_LOADED', 'Shipment pallet loaded', 'A pallet was moved to a terminal location during loading.'),
    ('SHIPMENT_PACKING_COMPLETED', 'Shipment packing completed', 'All pallets in the shipment were packed and the shipment is ready for loading.');

INSERT INTO sector (warehouse_id, code, name, type_id, description) VALUES
    (1, 'SPEC', 'Special', 1, 'Speciální pozice');

INSERT INTO location (sector_id, code, can_be_ordered, is_terminal) VALUES
    (1, 'PRIJEM', false, false),
    (1, 'VYSKL', false, false),
    (1, 'SHIP', false, true);

INSERT INTO job_position (department_id, code, name, description) VALUES
    (1, 'ADMIN', 'Administrator', 'System administrator');

INSERT INTO employee (first_name, last_name, employee_number, address, city, postal_code, shift_id, birth_date, hire_date, phone, email, is_active, job_position_id, system_username) VALUES
    ('GOD', 'USER', 'EMP000', 'X', 'X', 'X', 1, '1900-01-01', '1900-01-01', 'X', 'X', true, 1, 'GOD');

INSERT INTO employee_login (employee_id, username, password_hash) VALUES
    (1, 'GOD', '$2a$10$uZe0/LLTZp/7NVg3LATzS.GqrpEB6b1oljYZ6rCydU.cotIbj43Py');

INSERT INTO permission (module_id, code, name, description) VALUES
    (1, 'CUSTOMERS_READ', 'Read customers', 'View customer records and contact information.'),
    (1, 'CUSTOMERS_CREATE', 'Create customers', 'Create customer records.'),
    (1, 'CUSTOMERS_EDIT', 'Edit customers', 'Update customer records.'),
    (1, 'CUSTOMERS_DELETE', 'Delete customers', 'Delete customer records when permitted.'),
    (1, 'CUSTOMERS_MANAGE', 'Manage customer contacts', 'Create, update, and delete customer contacts.'),
    (2, 'EMPLOYEES_READ', 'Read employees', 'View employee records.'),
    (2, 'EMPLOYEES_MANAGE', 'Manage employee accounts', 'Create or remove employee logins and change employee active status.'),
    (2, 'EMPLOYEES_CREATE', 'Create employees', 'Create employee records.'),
    (2, 'EMPLOYEES_EDIT', 'Edit employees', 'Update employee records.'),
    (3, 'PRODUCTS_READ', 'Read products', 'View product records and stock summaries.'),
    (3, 'PRODUCTS_CREATE', 'Create products', 'Create product records.'),
    (3, 'PRODUCTS_SALE', 'Manage product sales status', 'Change whether products are available for sale.'),
    (3, 'PRODUCTS_EDIT', 'Edit products', 'Update product records.'),
    (4, 'WAREHOUSE_READ', 'Read warehouses', 'View warehouses, sectors, and locations.'),
    (4, 'WAREHOUSE_CREATE', 'Create warehouses', 'Create warehouses, sectors, and locations.'),
    (4, 'WAREHOUSE_EDIT', 'Edit warehouses', 'Update warehouses, sectors, and locations.'),
    (5, 'ORDERS_READ', 'Read orders', 'View customer orders and their details.'),
    (5, 'ORDERS_CREATE', 'Create orders', 'Create customer orders.'),
    (5, 'ORDERS_MANAGE', 'Manage orders', 'Change order status and manage order items.'),
    (5, 'ORDERS_EDIT', 'Edit orders', 'Update customer order details.'),
    (5, 'ORDERS_PICK', 'Pick orders', 'Pick allocated stock and complete order picking.'),
    (6, 'SHIPMENTS_READ', 'Read shipments', 'View shipments and their details.'),
    (6, 'SHIPMENTS_PROCESS', 'Process shipments', 'Pack shipment pallets, load them, and complete shipments.'),
    (7, 'STOCKS_READ', 'Read stock', 'View warehouse stock, items, and pallets.'),
    (7, 'STOCKS_MOVE', 'Move stock', 'Relocate warehouse items and pallets.'),
    (7, 'STOCKS_SPLIT', 'Split stock', 'Split warehouse items into separate ETI records.'),
    (8, 'PURCHASE_ORDERS_READ', 'Read purchase orders', 'View purchase orders and their details.'),
    (8, 'PURCHASE_ORDERS_CREATE', 'Create purchase orders', 'Create purchase orders.'),
    (8, 'PURCHASE_ORDERS_EDIT', 'Edit purchase orders', 'Update purchase order details and items.'),
    (8, 'PURCHASE_ORDERS_MANAGE', 'Manage purchase orders', 'Change purchase order status and receive ordered stock.'),
    (8, 'PURCHASE_ORDERS_DELETE', 'Delete purchase orders', 'Delete eligible purchase orders.'),
    (9, 'DEPARTMENTS_READ', 'Read departments', 'View departments and job positions.'),
    (9, 'DEPARTMENTS_CREATE', 'Create departments', 'Create departments and job positions.'),
    (9, 'DEPARTMENTS_EDIT', 'Edit departments', 'Update departments and job positions.'),
    (10, 'SUPPLIERS_READ', 'Read suppliers', 'View supplier records.'),
    (10, 'SUPPLIERS_CREATE', 'Create suppliers', 'Create supplier records.'),
    (10, 'SUPPLIERS_EDIT', 'Edit suppliers', 'Update supplier records.'),
    (10, 'SUPPLIERS_DELETE', 'Delete suppliers', 'Delete supplier records when permitted.'),
    (10, 'SUPPLIERS_MANAGE', 'Manage suppliers', 'Manage supplier records and supplier contacts.'),
    (11, 'REFERENCE_DATA_READ', 'Read reference data', 'View countries, packaging types, shifts, and sector types.'),
    (11, 'REFERENCE_DATA_CREATE', 'Create reference data', 'Create countries, packaging types, shifts, and sector types.'),
    (11, 'REFERENCE_DATA_EDIT', 'Edit reference data', 'Update countries, packaging types, shifts, and sector types.'),
    (12, 'ROLES_READ', 'Read roles', 'View roles and their permissions.'),
    (12, 'ROLES_CREATE', 'Create roles', 'Create system roles.'),
    (12, 'ROLES_EDIT', 'Edit roles', 'Update system roles.'),
    (12, 'ROLES_MANAGE', 'Manage role permissions', 'Add or remove permissions assigned to roles.'),
    (13, 'MODULES_READ', 'Read modules', 'View system modules and permissions.'),
    (13, 'MODULES_CREATE', 'Create modules', 'Create system modules.'),
    (13, 'MODULES_EDIT', 'Edit modules', 'Update system modules.'),
    (13, 'MODULES_MANAGE', 'Manage module permissions', 'Create and update permissions within system modules.'),
    (14, 'USERS_MANAGE', 'Manage users', 'Assign or remove roles for employee logins.'),
    (14, 'USERS_READ', 'Read users', 'View employee logins and assigned roles.'),
    (15, 'EVENTS_READ', 'Read event logs', 'View event logs and their steps.');

INSERT INTO employee_role (employee_id, role_id) VALUES
    (1, 1);

INSERT INTO role_permission (role_id, permission_id) VALUES
    (1, 1),
    (1, 2),
    (1, 3),
    (1, 4),
    (1, 5),
    (1, 6),
    (1, 7),
    (1, 8),
    (1, 9),
    (1, 10),
    (1, 11),
    (1, 12),
    (1, 13),
    (1, 14),
    (1, 15),
    (1, 16),
    (1, 17),
    (1, 18),
    (1, 19),
    (1, 20),
    (1, 21),
    (1, 22),
    (1, 23),
    (1, 24),
    (1, 25),
    (1, 26),
    (1, 27),
    (1, 28),
    (1, 29),
    (1, 30),
    (1, 31),
    (1, 32),
    (1, 33),
    (1, 34),
    (1, 35),
    (1, 36),
    (1, 37),
    (1, 38),
    (1, 39),
    (1, 40),
    (1, 41),
    (1, 42),
    (1, 43),
    (1, 44),
    (1, 45),
    (1, 46),
    (1, 47),
    (1, 48),
    (1, 49),
    (1, 50),
    (1, 51),
    (1, 52),
    (1, 53);
