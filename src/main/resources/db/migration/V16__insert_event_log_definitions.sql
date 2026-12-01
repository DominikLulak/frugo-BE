INSERT INTO event_log_definition (code, name, description)
VALUES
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

    ('USER_ROLE_ADDED', 'User role added', 'A role was assigned to a user.'),
    ('USER_ROLE_REMOVED', 'User role removed', 'A role was removed from a user.'),

    ('COUNTRY_CREATED', 'Country created', 'A new country was created.'),
    ('COUNTRY_UPDATED', 'Country updated', 'An existing country was modified.'),

    ('PACKAGING_CREATED', 'Packaging created', 'A new packaging type was created.'),
    ('PACKAGING_UPDATED', 'Packaging updated', 'An existing packaging type was modified.'),

    ('SHIFT_CREATED', 'Shift created', 'A new shift was created.'),
    ('SHIFT_UPDATED', 'Shift updated', 'An existing shift was modified.'),

    ('SECTOR_TYPE_CREATED', 'Sector type created', 'A new warehouse sector type was created.'),
    ('SECTOR_TYPE_UPDATED', 'Sector type updated', 'An existing warehouse sector type was modified.'),

    ('WAREHOUSE_SECTOR_CREATED', 'Warehouse sector created', 'A new sector was created in a warehouse.'),
    ('WAREHOUSE_SECTOR_UPDATED', 'Warehouse sector updated', 'An existing warehouse sector was modified.');