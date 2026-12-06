INSERT INTO event_log_definition (code, name, description)
VALUES
    (
        'EMPLOYEE_LOGIN_CREATED',
        'Employee login created',
        'Login credentials were created for an employee.'
    ),
    (
        'EMPLOYEE_LOGIN_DELETED',
        'Employee login deleted',
        'Login credentials were deleted for an employee.'
    ),
    (
        'EMPLOYEE_STATUS_CHANGED',
        'Employee status changed',
        'An employee was activated or deactivated.'
    );