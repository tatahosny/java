-- ============================================================
-- V2__seed_permissions_and_defaults.sql
-- Seed all permission definitions and default system data
-- ============================================================

-- ============================================================
-- PERMISSIONS SEED
-- ============================================================
INSERT INTO permissions (name, category, description) VALUES
-- Employee permissions
('employees.view',        'EMPLOYEES',    'View employee list and profiles'),
('employees.create',      'EMPLOYEES',    'Create new employee accounts'),
('employees.edit',        'EMPLOYEES',    'Edit employee information'),
('employees.delete',      'EMPLOYEES',    'Deactivate/delete employee accounts'),
('employees.export',      'EMPLOYEES',    'Export employee data'),

-- Attendance permissions
('attendance.view',             'ATTENDANCE', 'View attendance records'),
('attendance.create',           'ATTENDANCE', 'Manually create attendance records'),
('attendance.edit',             'ATTENDANCE', 'Edit attendance records'),
('attendance.delete',           'ATTENDANCE', 'Delete attendance records'),
('attendance.sessions.manage',  'ATTENDANCE', 'Create and manage attendance sessions'),
('attendance.reports.view',     'ATTENDANCE', 'View attendance reports'),
('attendance.reports.export',   'ATTENDANCE', 'Export attendance reports'),

-- Schedule permissions
('schedules.view',   'SCHEDULES', 'View work schedules'),
('schedules.create', 'SCHEDULES', 'Create work schedules'),
('schedules.edit',   'SCHEDULES', 'Edit work schedules'),
('schedules.delete', 'SCHEDULES', 'Delete work schedules'),

-- Leave permissions
('leaves.view',    'LEAVES', 'View leave requests'),
('leaves.request', 'LEAVES', 'Submit leave requests'),
('leaves.approve', 'LEAVES', 'Approve leave requests'),
('leaves.reject',  'LEAVES', 'Reject leave requests'),
('leaves.manage',  'LEAVES', 'Full leave management access'),

-- Warning permissions
('warnings.view',   'WARNINGS', 'View employee warnings'),
('warnings.create', 'WARNINGS', 'Create manual warnings'),
('warnings.edit',   'WARNINGS', 'Edit warning information'),
('warnings.delete', 'WARNINGS', 'Delete/dismiss warnings'),

-- Permission management
('permissions.view',   'PERMISSIONS', 'View permission assignments'),
('permissions.manage', 'PERMISSIONS', 'Modify permission assignments'),

-- System permissions
('settings.view',          'SYSTEM', 'View system settings'),
('settings.manage',        'SYSTEM', 'Modify system settings'),
('notifications.view',     'SYSTEM', 'View notifications'),
('notifications.manage',   'SYSTEM', 'Manage notification routing'),
('audit.view',             'SYSTEM', 'View audit logs');

-- ============================================================
-- DEFAULT DEPARTMENTS
-- ============================================================
INSERT INTO departments (name, description) VALUES
('Human Resources', 'HR and people management'),
('Information Technology', 'Software and IT infrastructure'),
('Finance', 'Finance and accounting'),
('Operations', 'Day-to-day operational activities'),
('Management', 'Executive and senior management');

-- ============================================================
-- DEFAULT JOB TITLES
-- ============================================================
INSERT INTO job_titles (name, description) VALUES
('Software Engineer', 'Software development and engineering'),
('HR Manager', 'Human resources management'),
('Accountant', 'Financial and accounting operations'),
('Team Lead', 'Team leadership and coordination'),
('Director', 'Departmental director'),
('System Administrator', 'IT systems administration'),
('Junior Developer', 'Entry-level software development'),
('Project Manager', 'Project planning and execution');

-- ============================================================
-- DEFAULT LEAVE TYPES
-- ============================================================
INSERT INTO leave_types (name, description, is_paid, max_days_per_year, requires_attachment) VALUES
('Annual Leave',    'Yearly paid vacation leave',                  TRUE,  21,  FALSE),
('Sick Leave',      'Medical illness leave',                       TRUE,  14,  TRUE),
('Emergency Leave', 'Unexpected personal emergency leave',         TRUE,  3,   FALSE),
('Unpaid Leave',    'Leave without pay',                           FALSE, 30,  FALSE),
('Maternity Leave', 'Maternity/paternity leave',                   TRUE,  90,  TRUE),
('Study Leave',     'Educational and examination leave',           TRUE,  10,  TRUE);

-- ============================================================
-- DEFAULT WORK SCHEDULE (Sun-Thu 9AM-3PM, Fri-Sat off)
-- ============================================================
INSERT INTO work_schedules (name, description, is_default) VALUES
('Standard Schedule', 'Default Sunday-Thursday 9AM to 3PM schedule', TRUE);

INSERT INTO schedule_days (schedule_id, day_of_week, is_working_day, start_time, end_time, late_threshold_minutes, early_departure_threshold, break_duration_minutes)
SELECT
    ws.id,
    day_info.day_of_week,
    day_info.is_working_day,
    day_info.start_time::TIME,
    day_info.end_time::TIME,
    30,
    '12:00:00'::TIME,
    0
FROM work_schedules ws,
(VALUES
    (0, TRUE, '09:00', '15:00'),  -- Sunday
    (1, TRUE, '09:00', '15:00'),  -- Monday
    (2, TRUE, '09:00', '15:00'),  -- Tuesday
    (3, TRUE, '09:00', '15:00'),  -- Wednesday
    (4, TRUE, '09:00', '15:00'),  -- Thursday
    (5, FALSE, NULL, NULL),        -- Friday (off)
    (6, FALSE, NULL, NULL)         -- Saturday (off)
) AS day_info(day_of_week, is_working_day, start_time, end_time)
WHERE ws.is_default = TRUE;

-- ============================================================
-- DEFAULT SYSTEM SETTINGS
-- ============================================================
INSERT INTO system_settings (setting_key, setting_value, data_type, description, category) VALUES
('company.name',              'My Company',           'STRING',  'Company display name',                  'COMPANY'),
('company.logo_path',         NULL,                   'STRING',  'Path to company logo file',             'COMPANY'),
('company.timezone',          'Asia/Riyadh',          'STRING',  'System timezone identifier',            'COMPANY'),
('company.date_format',       'yyyy-MM-dd',           'STRING',  'Date display format',                   'COMPANY'),
('company.time_format',       'HH:mm:ss',             'STRING',  'Time display format',                   'COMPANY'),
('qr.rotation_interval',      '60',                   'INTEGER', 'QR code rotation interval in seconds',  'QR'),
('qr.token_expiration',       '90',                   'INTEGER', 'QR token expiration in seconds',        'QR'),
('attendance.grace_minutes',  '30',                   'INTEGER', 'Late arrival grace period in minutes',  'ATTENDANCE'),
('attendance.early_threshold','12:00',                'STRING',  'Early departure threshold time',        'ATTENDANCE'),
('security.max_login_attempts','5',                   'INTEGER', 'Max failed login attempts before lock', 'SECURITY'),
('security.lockout_minutes',  '30',                   'INTEGER', 'Account lockout duration in minutes',   'SECURITY'),
('session.access_expiry_ms',  '900000',               'INTEGER', 'JWT access token expiry in ms',         'SECURITY'),
('session.refresh_expiry_days','7',                   'INTEGER', 'Refresh token expiry in days',          'SECURITY'),
('absence.default_allowance', '2',                    'INTEGER', 'Default monthly absence allowance',     'ATTENDANCE'),
('warnings.auto_generate',    'true',                 'BOOLEAN', 'Enable automatic warning generation',   'WARNINGS');
