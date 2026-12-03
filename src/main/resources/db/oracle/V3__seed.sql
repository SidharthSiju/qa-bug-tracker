INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000001', 'Payment confirmation update', 'Sample change request for Payment confirmation update',
       (SELECT id FROM project WHERE project_code = 'PAYMENT'), 'UAT', 'HIGH', 'HIGH',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'QA_IN_PROGRESS', SYSDATE - 10, SYSDATE + 5,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000002', 'CRM contact import', 'Sample change request for CRM contact import',
       (SELECT id FROM project WHERE project_code = 'CRM'), 'SIT', 'MEDIUM', 'MEDIUM',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'READY_FOR_QA', SYSDATE - 5, SYSDATE + 12,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000003', 'Billing tax calculation', 'Sample change request for Billing tax calculation',
       (SELECT id FROM project WHERE project_code = 'BILLING'), 'DEV', 'HIGH', 'HIGH',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'DEVELOPMENT', SYSDATE - 2, SYSDATE + 20,
       (SELECT id FROM users WHERE username = 'cr.manager'), (SELECT id FROM users WHERE username = 'cr.manager')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000004', 'Payment refund workflow', 'Sample change request for Payment refund workflow',
       (SELECT id FROM project WHERE project_code = 'PAYMENT'), 'UAT', 'MEDIUM', 'MEDIUM',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'QA_IN_PROGRESS', SYSDATE - 8, SYSDATE + 7,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000005', 'CRM lead scoring', 'Sample change request for CRM lead scoring',
       (SELECT id FROM project WHERE project_code = 'CRM'), 'SIT', 'HIGH', 'MEDIUM',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'DEVELOPMENT', SYSDATE - 6, SYSDATE + 14,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000006', 'Billing invoice export', 'Sample change request for Billing invoice export',
       (SELECT id FROM project WHERE project_code = 'BILLING'), 'DEV', 'LOW', 'LOW',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'CREATED', SYSDATE - 3, SYSDATE + 18,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000007', 'Payment gateway upgrade', 'Sample change request for Payment gateway upgrade',
       (SELECT id FROM project WHERE project_code = 'PAYMENT'), 'UAT', 'HIGH', 'HIGH',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'QA_BLOCKED', SYSDATE - 12, SYSDATE + 3,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000008', 'CRM email sync', 'Sample change request for CRM email sync',
       (SELECT id FROM project WHERE project_code = 'CRM'), 'SIT', 'MEDIUM', 'LOW',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'READY_FOR_QA', SYSDATE - 4, SYSDATE + 9,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000009', 'Billing discount engine', 'Sample change request for Billing discount engine',
       (SELECT id FROM project WHERE project_code = 'BILLING'), 'DEV', 'HIGH', 'HIGH',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'UAT', SYSDATE - 15, SYSDATE + 6,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000010', 'Payment fraud check', 'Sample change request for Payment fraud check',
       (SELECT id FROM project WHERE project_code = 'PAYMENT'), 'UAT', 'MEDIUM', 'MEDIUM',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'QA_COMPLETED', SYSDATE - 20, SYSDATE - 1,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000011', 'CRM reporting dashboard', 'Sample change request for CRM reporting dashboard',
       (SELECT id FROM project WHERE project_code = 'CRM'), 'SIT', 'LOW', 'MEDIUM',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'CREATED', SYSDATE - 1, SYSDATE + 15,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO change_request (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
                            development_owner_id, qa_lead_id, status, planned_start_date, planned_end_date,
                            created_by, updated_by)
SELECT IT_CHANGE_REQUEST_SEQ.NEXTVAL, 'CR-2026-000012', 'Billing payment reminder', 'Sample change request for Billing payment reminder',
       (SELECT id FROM project WHERE project_code = 'BILLING'), 'DEV', 'MEDIUM', 'LOW',
       (SELECT id FROM users WHERE username = 'developer'), (SELECT id FROM users WHERE username = 'qa.lead'),
       'DEVELOPMENT', SYSDATE - 7, SYSDATE + 11,
       (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM users WHERE username = 'admin')
FROM dual;

INSERT INTO test_cycle (id, cr_id, cycle_number, name, start_date, end_date, status, created_by)
SELECT IT_TEST_CYCLE_SEQ.NEXTVAL, (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'), 1, 'Payment Cycle 1',
       SYSDATE - 3, NULL, 'IN_PROGRESS', (SELECT id FROM users WHERE username = 'qa.lead')
FROM dual;

INSERT INTO test_cycle (id, cr_id, cycle_number, name, start_date, end_date, status, created_by)
SELECT IT_TEST_CYCLE_SEQ.NEXTVAL, (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000002'), 1, 'CRM Cycle 1',
       NULL, NULL, 'NOT_STARTED', (SELECT id FROM users WHERE username = 'qa.lead')
FROM dual;

INSERT INTO test_case (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result,
                       status, executed_by, executed_at)
SELECT IT_TEST_CASE_SEQ.NEXTVAL, 'TC-2026-000001', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       (SELECT id FROM test_cycle WHERE cr_id = (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001') AND cycle_number = 1),
       'Verify payment confirmation', 'Verify payment confirmation', 'Expected behaviour for Verify payment confirmation',
       'Observed behaviour for Verify payment confirmation', 'PASS',
       (SELECT id FROM users WHERE username = 'qa.tester'), SYSDATE - 1
FROM dual;

INSERT INTO test_case (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result,
                       status, executed_by, executed_at)
SELECT IT_TEST_CASE_SEQ.NEXTVAL, 'TC-2026-000002', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       (SELECT id FROM test_cycle WHERE cr_id = (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001') AND cycle_number = 1),
       'Verify payment failure path', 'Verify payment failure path', 'Expected behaviour for Verify payment failure path',
       'Observed behaviour for Verify payment failure path', 'FAIL',
       (SELECT id FROM users WHERE username = 'qa.tester'), SYSDATE - 1
FROM dual;

INSERT INTO test_case (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result,
                       status, executed_by, executed_at)
SELECT IT_TEST_CASE_SEQ.NEXTVAL, 'TC-2026-000003', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000002'),
       (SELECT id FROM test_cycle WHERE cr_id = (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000002') AND cycle_number = 1),
       'Verify contact import', 'Verify contact import', 'Expected behaviour for Verify contact import',
       NULL, 'NOT_EXECUTED', NULL, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000001', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       (SELECT id FROM test_case WHERE test_case_number = 'TC-2026-000002'),
       'Payment confirmation fails intermittently', 'Description for Payment confirmation fails intermittently',
       '1. Open application 2. Reproduce Payment confirmation fails intermittently',
       'The operation should complete without errors.', 'Actual behaviour for Payment confirmation fails intermittently',
       'CRITICAL', 'P1', 'RETESTING', 'UAT', 'Payment Portal', 'Confirmation',
       (SELECT id FROM users WHERE username = 'qa.tester'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 4, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000002', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       NULL, 'Payment total rounded incorrectly', 'Description for Payment total rounded incorrectly',
       '1. Open application 2. Reproduce Payment total rounded incorrectly',
       'The operation should complete without errors.', 'Actual behaviour for Payment total rounded incorrectly',
       'MAJOR', 'P2', 'IN_DEVELOPMENT', 'UAT', 'Payment Portal', 'Total',
       (SELECT id FROM users WHERE username = 'qa.tester'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 3, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000003', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000002'),
       NULL, 'CRM import fails for large files', 'Description for CRM import fails for large files',
       '1. Open application 2. Reproduce CRM import fails for large files',
       'The operation should complete without errors.', 'Actual behaviour for CRM import fails for large files',
       'BLOCKER', 'P1', 'OPEN', 'SIT', 'CRM', 'Import',
       (SELECT id FROM users WHERE username = 'qa.lead'), NULL,
       SYSDATE - 1, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000004', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       NULL, 'Confirmation email not sent', 'Description for Confirmation email not sent',
       '1. Open application 2. Reproduce Confirmation email not sent',
       'The operation should complete without errors.', 'Actual behaviour for Confirmation email not sent',
       'MINOR', 'P3', 'CLOSED', 'UAT', 'Payment Portal', 'Notification',
       (SELECT id FROM users WHERE username = 'qa.tester'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 8, 'FIXED'
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000005', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000003'),
       NULL, 'Billing tax calculation wrong for EU', 'Description for Billing tax calculation wrong for EU',
       '1. Open application 2. Reproduce Billing tax calculation wrong for EU',
       'The operation should complete without errors.', 'Actual behaviour for Billing tax calculation wrong for EU',
       'CRITICAL', 'P1', 'ASSIGNED', 'DEV', 'Billing System', 'Total',
       (SELECT id FROM users WHERE username = 'qa.lead'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 2, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000006', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000002'),
       NULL, 'CRM contact import duplicates records', 'Description for CRM contact import duplicates records',
       '1. Open application 2. Reproduce CRM contact import duplicates records',
       'The operation should complete without errors.', 'Actual behaviour for CRM contact import duplicates records',
       'MAJOR', 'P2', 'OPEN', 'SIT', 'CRM', 'Import',
       (SELECT id FROM users WHERE username = 'qa.tester'), NULL,
       SYSDATE - 1, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000007', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       (SELECT id FROM test_case WHERE test_case_number = 'TC-2026-000002'),
       'Payment retry not triggered', 'Description for Payment retry not triggered',
       '1. Open application 2. Reproduce Payment retry not triggered',
       'The operation should complete without errors.', 'Actual behaviour for Payment retry not triggered',
       'MINOR', 'P3', 'READY_FOR_RETEST', 'UAT', 'Payment Portal', 'Confirmation',
       (SELECT id FROM users WHERE username = 'qa.tester'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 5, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000008', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000003'),
       NULL, 'Invoice PDF generation timeout', 'Description for Invoice PDF generation timeout',
       '1. Open application 2. Reproduce Invoice PDF generation timeout',
       'The operation should complete without errors.', 'Actual behaviour for Invoice PDF generation timeout',
       'BLOCKER', 'P1', 'IN_ANALYSIS', 'DEV', 'Billing System', 'Export',
       (SELECT id FROM users WHERE username = 'qa.lead'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 3, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000009', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       NULL, 'Currency conversion off by one cent', 'Description for Currency conversion off by one cent',
       '1. Open application 2. Reproduce Currency conversion off by one cent',
       'The operation should complete without errors.', 'Actual behaviour for Currency conversion off by one cent',
       'MAJOR', 'P2', 'REJECTED', 'UAT', 'Payment Portal', 'Total',
       (SELECT id FROM users WHERE username = 'qa.tester'), NULL,
       SYSDATE - 6, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000010', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000002'),
       NULL, 'CRM import stops after 10k records', 'Description for CRM import stops after 10k records',
       '1. Open application 2. Reproduce CRM import stops after 10k records',
       'The operation should complete without errors.', 'Actual behaviour for CRM import stops after 10k records',
       'TRIVIAL', 'P4', 'OPEN', 'SIT', 'CRM', 'Import',
       (SELECT id FROM users WHERE username = 'qa.lead'), NULL,
       SYSDATE - 1, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000011', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000003'),
       NULL, 'Discount engine applies twice', 'Description for Discount engine applies twice',
       '1. Open application 2. Reproduce Discount engine applies twice',
       'The operation should complete without errors.', 'Actual behaviour for Discount engine applies twice',
       'CRITICAL', 'P1', 'FIXED', 'DEV', 'Billing System', 'Discount',
       (SELECT id FROM users WHERE username = 'qa.tester'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 7, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000012', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       NULL, 'Payment page session expires early', 'Description for Payment page session expires early',
       '1. Open application 2. Reproduce Payment page session expires early',
       'The operation should complete without errors.', 'Actual behaviour for Payment page session expires early',
       'MINOR', 'P3', 'CLOSED', 'UAT', 'Payment Portal', 'Auth',
       (SELECT id FROM users WHERE username = 'qa.tester'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 9, 'FIXED'
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000013', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000002'),
       NULL, 'Email sync fails with attachments', 'Description for Email sync fails with attachments',
       '1. Open application 2. Reproduce Email sync fails with attachments',
       'The operation should complete without errors.', 'Actual behaviour for Email sync fails with attachments',
       'MAJOR', 'P2', 'IN_DEVELOPMENT', 'SIT', 'CRM', 'Email',
       (SELECT id FROM users WHERE username = 'qa.lead'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 4, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000014', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000003'),
       NULL, 'Billing reminder scheduled at wrong time', 'Description for Billing reminder scheduled at wrong time',
       '1. Open application 2. Reproduce Billing reminder scheduled at wrong time',
       'The operation should complete without errors.', 'Actual behaviour for Billing reminder scheduled at wrong time',
       'MINOR', 'P3', 'OPEN', 'DEV', 'Billing System', 'Reminder',
       (SELECT id FROM users WHERE username = 'qa.tester'), NULL,
       SYSDATE - 2, NULL
FROM dual;

INSERT INTO bug (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
                 actual_result, severity, priority, status, environment, application, module, reported_by,
                 assigned_to, reported_at, resolution)
SELECT IT_BUG_SEQ.NEXTVAL, 'BUG-2026-000015', (SELECT id FROM change_request WHERE cr_number = 'CR-2026-000001'),
       NULL, 'Fraud check false positive', 'Description for Fraud check false positive',
       '1. Open application 2. Reproduce Fraud check false positive',
       'The operation should complete without errors.', 'Actual behaviour for Fraud check false positive',
       'CRITICAL', 'P1', 'REOPENED', 'UAT', 'Payment Portal', 'Fraud',
       (SELECT id FROM users WHERE username = 'qa.tester'), (SELECT id FROM users WHERE username = 'developer'),
       SYSDATE - 5, NULL
FROM dual;
