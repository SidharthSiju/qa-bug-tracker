SET search_path TO crqa;

WITH u AS (SELECT id, username FROM users),
     p AS (SELECT id, project_code FROM project)
INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT nextval('IT_change_request_seq'), v.cr_number,
       v.cr_name,
       'Sample change request for ' || v.cr_name,
       p.id,
       v.environment,
       v.priority,
       v.complexity,
       dev.id,
       qa.id,
       v.status,
       CURRENT_TIMESTAMP + (v.start_days::text || ' days')::interval,
       CURRENT_TIMESTAMP + (v.end_days::text || ' days')::interval,
       admin.id,
       admin.id
FROM (VALUES
    ('CR-2026-000001', 'Payment confirmation update', 'PAYMENT', 'UAT', 'HIGH', 'HIGH', 'QA_IN_PROGRESS', -10, 5),
    ('CR-2026-000002', 'CRM contact import', 'CRM', 'SIT', 'MEDIUM', 'MEDIUM', 'READY_FOR_QA', -5, 12),
    ('CR-2026-000003', 'Billing tax calculation', 'BILLING', 'DEV', 'HIGH', 'HIGH', 'DEVELOPMENT', -2, 20),
    ('CR-2026-000004', 'Payment refund workflow', 'PAYMENT', 'UAT', 'MEDIUM', 'MEDIUM', 'QA_IN_PROGRESS', -8, 7),
    ('CR-2026-000005', 'CRM lead scoring', 'CRM', 'SIT', 'HIGH', 'MEDIUM', 'DEVELOPMENT', -6, 14),
    ('CR-2026-000006', 'Billing invoice export', 'BILLING', 'DEV', 'LOW', 'LOW', 'CREATED', -3, 18),
    ('CR-2026-000007', 'Payment gateway upgrade', 'PAYMENT', 'UAT', 'HIGH', 'HIGH', 'QA_BLOCKED', -12, 3),
    ('CR-2026-000008', 'CRM email sync', 'CRM', 'SIT', 'MEDIUM', 'LOW', 'READY_FOR_QA', -4, 9),
    ('CR-2026-000009', 'Billing discount engine', 'BILLING', 'DEV', 'HIGH', 'HIGH', 'UAT', -15, 6),
    ('CR-2026-000010', 'Payment fraud check', 'PAYMENT', 'UAT', 'MEDIUM', 'MEDIUM', 'QA_COMPLETED', -20, -1),
    ('CR-2026-000011', 'CRM reporting dashboard', 'CRM', 'SIT', 'LOW', 'MEDIUM', 'CREATED', -1, 15),
    ('CR-2026-000012', 'Billing payment reminder', 'BILLING', 'DEV', 'MEDIUM', 'LOW', 'DEVELOPMENT', -7, 11)
) AS v(cr_number, cr_name, project_code, environment, priority, complexity, status, start_days, end_days)
JOIN p ON p.project_code = v.project_code
JOIN u dev ON dev.username = 'developer'
JOIN u qa ON qa.username = 'qa.lead'
JOIN u admin ON admin.username = 'admin';

WITH u AS (SELECT id, username FROM users),
     cr AS (SELECT id, cr_number FROM change_request)
INSERT INTO test_cycle (id, cr_id, cycle_number, name, start_date, end_date, status, created_by)
SELECT nextval('IT_test_cycle_seq'), cr.id, v.cycle_number, v.name,
       CASE WHEN v.status = 'NOT_STARTED' THEN NULL ELSE CURRENT_TIMESTAMP - INTERVAL '3 days' END,
       NULL,
       v.status,
       qa.id
FROM (VALUES
    ('CR-2026-000001', 1, 'Payment Cycle 1', 'IN_PROGRESS'),
    ('CR-2026-000002', 1, 'CRM Cycle 1', 'NOT_STARTED')
) AS v(cr_number, cycle_number, name, status)
JOIN cr ON cr.cr_number = v.cr_number
JOIN u qa ON qa.username = 'qa.lead';

WITH u AS (SELECT id, username FROM users),
     cr AS (SELECT id, cr_number FROM change_request),
     cyc AS (SELECT id, cr_id, cycle_number FROM test_cycle)
INSERT INTO test_case (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result,
                       status, executed_by, executed_at)
SELECT nextval('IT_test_case_seq'), v.test_case_number,
       cr.id,
       cyc.id,
       v.title,
       v.title,
       'Expected behaviour for ' || v.title,
       CASE WHEN v.status IN ('PASS', 'FAIL') THEN 'Observed behaviour for ' || v.title ELSE NULL END,
       v.status,
       CASE WHEN v.status IN ('PASS', 'FAIL') THEN u.id ELSE NULL END,
       CASE WHEN v.status IN ('PASS', 'FAIL') THEN CURRENT_TIMESTAMP - INTERVAL '1 day' ELSE NULL END
FROM (VALUES
    ('TC-2026-000001', 'CR-2026-000001', 1, 'Verify payment confirmation', 'PASS'),
    ('TC-2026-000002', 'CR-2026-000001', 1, 'Verify payment failure path', 'FAIL'),
    ('TC-2026-000003', 'CR-2026-000002', 1, 'Verify contact import', 'NOT_EXECUTED')
) AS v(test_case_number, cr_number, cycle_number, title, status)
JOIN cr ON cr.cr_number = v.cr_number
JOIN cyc ON cyc.cr_id = cr.id AND cyc.cycle_number = v.cycle_number
JOIN u ON u.username = 'qa.tester';

WITH u AS (SELECT id, username FROM users),
     cr AS (SELECT id, cr_number FROM change_request),
     tc AS (SELECT id, test_case_number FROM test_case)
INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT nextval('IT_bug_seq'), v.bug_number,
       cr.id,
       tc.id,
       v.title,
       'Description for ' || v.title,
       '1. Open application 2. Reproduce ' || v.title,
       'The operation should complete without errors.',
       'Actual behaviour for ' || v.title,
       v.severity,
       v.priority,
       v.status,
       v.environment,
       v.application,
       v.module,
       reporter.id,
       assignee.id,
       CURRENT_TIMESTAMP + (v.reported_days::text || ' days')::interval,
       v.resolution
FROM (VALUES
    ('BUG-2026-000001', 'CR-2026-000001', 'TC-2026-000002', 'Payment confirmation fails intermittently', 'CRITICAL', 'P1', 'RETESTING', 'UAT', 'Payment Portal', 'Confirmation', 'qa.tester', 'developer', -4, NULL),
    ('BUG-2026-000002', 'CR-2026-000001', NULL, 'Payment total rounded incorrectly', 'MAJOR', 'P2', 'IN_DEVELOPMENT', 'UAT', 'Payment Portal', 'Total', 'qa.tester', 'developer', -3, NULL),
    ('BUG-2026-000003', 'CR-2026-000002', NULL, 'CRM import fails for large files', 'BLOCKER', 'P1', 'OPEN', 'SIT', 'CRM', 'Import', 'qa.lead', NULL, -1, NULL),
    ('BUG-2026-000004', 'CR-2026-000001', NULL, 'Confirmation email not sent', 'MINOR', 'P3', 'CLOSED', 'UAT', 'Payment Portal', 'Notification', 'qa.tester', 'developer', -8, 'FIXED'),
    ('BUG-2026-000005', 'CR-2026-000003', NULL, 'Billing tax calculation wrong for EU', 'CRITICAL', 'P1', 'ASSIGNED', 'DEV', 'Billing System', 'Total', 'qa.lead', 'developer', -2, NULL),
    ('BUG-2026-000006', 'CR-2026-000002', NULL, 'CRM contact import duplicates records', 'MAJOR', 'P2', 'OPEN', 'SIT', 'CRM', 'Import', 'qa.tester', NULL, -1, NULL),
    ('BUG-2026-000007', 'CR-2026-000001', 'TC-2026-000002', 'Payment retry not triggered', 'MINOR', 'P3', 'READY_FOR_RETEST', 'UAT', 'Payment Portal', 'Confirmation', 'qa.tester', 'developer', -5, NULL),
    ('BUG-2026-000008', 'CR-2026-000003', NULL, 'Invoice PDF generation timeout', 'BLOCKER', 'P1', 'IN_ANALYSIS', 'DEV', 'Billing System', 'Export', 'qa.lead', 'developer', -3, NULL),
    ('BUG-2026-000009', 'CR-2026-000001', NULL, 'Currency conversion off by one cent', 'MAJOR', 'P2', 'REJECTED', 'UAT', 'Payment Portal', 'Total', 'qa.tester', NULL, -6, NULL),
    ('BUG-2026-000010', 'CR-2026-000002', NULL, 'CRM import stops after 10k records', 'TRIVIAL', 'P4', 'OPEN', 'SIT', 'CRM', 'Import', 'qa.lead', NULL, -1, NULL),
    ('BUG-2026-000011', 'CR-2026-000003', NULL, 'Discount engine applies twice', 'CRITICAL', 'P1', 'FIXED', 'DEV', 'Billing System', 'Discount', 'qa.tester', 'developer', -7, NULL),
    ('BUG-2026-000012', 'CR-2026-000001', NULL, 'Payment page session expires early', 'MINOR', 'P3', 'CLOSED', 'UAT', 'Payment Portal', 'Auth', 'qa.tester', 'developer', -9, 'FIXED'),
    ('BUG-2026-000013', 'CR-2026-000002', NULL, 'Email sync fails with attachments', 'MAJOR', 'P2', 'IN_DEVELOPMENT', 'SIT', 'CRM', 'Email', 'qa.lead', 'developer', -4, NULL),
    ('BUG-2026-000014', 'CR-2026-000003', NULL, 'Billing reminder scheduled at wrong time', 'MINOR', 'P3', 'OPEN', 'DEV', 'Billing System', 'Reminder', 'qa.tester', NULL, -2, NULL),
    ('BUG-2026-000015', 'CR-2026-000001', NULL, 'Fraud check false positive', 'CRITICAL', 'P1', 'REOPENED', 'UAT', 'Payment Portal', 'Fraud', 'qa.tester', 'developer', -5, NULL)
) AS v(bug_number, cr_number, test_case_number, title, severity, priority, status, environment, application, module,
       reported_by, assigned_to, reported_days, resolution)
JOIN cr ON cr.cr_number = v.cr_number
LEFT JOIN tc ON tc.test_case_number = v.test_case_number
JOIN u reporter ON reporter.username = v.reported_by
LEFT JOIN u assignee ON assignee.username = v.assigned_to;
