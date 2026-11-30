-- Test cases get "Type" and "Status Comments" fields. Oracle version of
-- db/postgresql/V35__test_case_type_and_status_comments.sql (archive rebuilt the same way).

ALTER TABLE IT_test_case ADD (test_type VARCHAR2(50 CHAR), status_comments VARCHAR2(4000 CHAR));

ALTER TABLE IT_test_case_archive RENAME TO IT_tc_archive_old;
CREATE TABLE IT_test_case_archive AS SELECT * FROM IT_test_case WHERE 1=0;
ALTER TABLE IT_test_case_archive ADD (archived_at TIMESTAMP, archived_by NUMBER(19,0));

INSERT INTO IT_test_case_archive (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, status, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, portal_status, archived_at, archived_by)
SELECT id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, status, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, portal_status, archived_at, archived_by FROM IT_tc_archive_old;

DROP TABLE IT_tc_archive_old;
